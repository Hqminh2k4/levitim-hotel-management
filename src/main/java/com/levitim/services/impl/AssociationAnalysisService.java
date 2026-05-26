package com.levitim.services.impl;

import com.levitim.dao.impl.AssociationMiningDAO;
import com.levitim.dto.stats.AssociationAnalysisResult;
import com.levitim.dto.stats.AssociationRuleResult;
import com.levitim.dto.stats.AssociationTransaction;
import com.levitim.services.ServiceException;
import weka.associations.Apriori;
import weka.associations.AssociationRule;
import weka.associations.AssociationRules;
import weka.associations.FPGrowth;
import weka.associations.Item;
import weka.core.Attribute;
import weka.core.DenseInstance;
import weka.core.Instance;
import weka.core.Instances;
import weka.core.Utils;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class AssociationAnalysisService {

    public static final String ALGO_FP_GROWTH = "FP-Growth";
    public static final String ALGO_APRIORI = "Apriori";
    private static final double MAX_ITEM_SUPPORT_RATIO = 0.85;

    private final AssociationMiningDAO dao;

    public AssociationAnalysisService() {
        this(new AssociationMiningDAO());
    }

    public AssociationAnalysisService(AssociationMiningDAO dao) {
        this.dao = dao;
    }

    public AssociationAnalysisResult analyze(LocalDate from,
                                             LocalDate to,
                                             String algorithm,
                                             double minSupport,
                                             double minConfidence,
                                             double minLift,
                                             int maxRules) {
        validate(from, to, minSupport, minConfidence, minLift, maxRules);
        try {
            List<AssociationTransaction> transactions = dao.findCompletedReservationTransactions(from, to);
            if (transactions.size() < 3) {
                return new AssociationAnalysisResult(resolveAlgorithm(algorithm), transactions.size(), countItems(transactions), List.of());
            }
            Instances instances = toWekaInstances(transactions);
            if (instances.numAttributes() < 2) {
                return new AssociationAnalysisResult(resolveAlgorithm(algorithm), transactions.size(), instances.numAttributes(), List.of());
            }
            AssociationRules rules = runWeka(instances, resolveAlgorithm(algorithm), minSupport, minConfidence, maxRules);
            List<AssociationRuleResult> out = rules.getRules().stream()
                    .map(rule -> toResult(rule, transactions.size()))
                    .filter(r -> r.lift() >= minLift)
                    .filter(this::isMeaningfulBusinessRule)
                    .sorted(Comparator
                            .comparingDouble(AssociationRuleResult::lift).reversed()
                            .thenComparing(Comparator.comparingDouble(AssociationRuleResult::confidence).reversed()))
                    .limit(maxRules)
                    .toList();
            return new AssociationAnalysisResult(resolveAlgorithm(algorithm), transactions.size(), instances.numAttributes(), out);
        } catch (ServiceException e) {
            throw e;
        } catch (SQLException e) {
            throw new ServiceException("Không tải được dữ liệu phân tích xu hướng tiêu dùng: " + e.getMessage(), e);
        } catch (Exception e) {
            throw new ServiceException("Không chạy được thuật toán luật kết hợp: " + e.getMessage(), e);
        }
    }

    private AssociationRules runWeka(Instances instances,
                                     String algorithm,
                                     double minSupport,
                                     double minConfidence,
                                     int maxRules) throws Exception {
        if (ALGO_APRIORI.equals(algorithm)) {
            Apriori apriori = new Apriori();
            apriori.setLowerBoundMinSupport(minSupport);
            apriori.setUpperBoundMinSupport(Math.max(minSupport, 1.0));
            apriori.setMinMetric(minConfidence);
            apriori.setNumRules(maxRules);
            apriori.buildAssociations(instances);
            return apriori.getAssociationRules();
        }
        FPGrowth fp = new FPGrowth();
        fp.setLowerBoundMinSupport(minSupport);
        fp.setUpperBoundMinSupport(Math.max(minSupport, 1.0));
        fp.setMinMetric(minConfidence);
        fp.setNumRulesToFind(maxRules);
        fp.setPositiveIndex(1);
        fp.buildAssociations(instances);
        return fp.getAssociationRules();
    }

    private Instances toWekaInstances(List<AssociationTransaction> transactions) {
        Map<String, Integer> itemFrequency = itemFrequency(transactions);
        int txCount = Math.max(1, transactions.size());
        List<String> itemNames = itemFrequency.entrySet().stream()
                .filter(e -> e.getValue() >= 2)
                .filter(e -> e.getValue() / (double) txCount < MAX_ITEM_SUPPORT_RATIO)
                .filter(e -> !isLowValueAlwaysTrueItem(e.getKey()))
                .map(Map.Entry::getKey)
                .distinct()
                .sorted()
                .toList();
        ArrayList<Attribute> attrs = new ArrayList<>();
        List<String> present = List.of("t");
        for (String item : itemNames) {
            attrs.add(new Attribute(item, present));
        }
        Instances data = new Instances("levitim_consumer_trends", attrs, transactions.size());
        for (AssociationTransaction tx : transactions) {
            double[] values = new double[attrs.size()];
            java.util.Arrays.fill(values, Utils.missingValue());
            Set<String> basket = tx.items();
            for (int i = 0; i < attrs.size(); i++) {
                if (basket.contains(attrs.get(i).name())) {
                    values[i] = 0.0;
                }
            }
            Instance instance = new DenseInstance(1.0, values);
            data.add(instance);
        }
        return data;
    }

    private Map<String, Integer> itemFrequency(List<AssociationTransaction> transactions) {
        Map<String, Integer> frequency = new HashMap<>();
        for (AssociationTransaction tx : transactions) {
            if (tx == null || tx.items() == null) {
                continue;
            }
            for (String item : tx.items()) {
                if (item != null && !item.isBlank()) {
                    frequency.merge(item, 1, Integer::sum);
                }
            }
        }
        return frequency;
    }

    private AssociationRuleResult toResult(AssociationRule rule, int transactionCount) {
        String premise = itemText(rule.getPremise());
        String consequence = itemText(rule.getConsequence());
        double support = transactionCount <= 0 ? 0d : rule.getTotalSupport() / (double) transactionCount;
        double confidence = safeMetric(rule.getPrimaryMetricValue());
        double lift = metric(rule, "Lift");
        return new AssociationRuleResult(
                premise,
                consequence,
                support,
                confidence,
                lift,
                rule.getTotalSupport(),
                transactionCount,
                explanation(premise, consequence, confidence),
                suggestion(premise, consequence, confidence, lift));
    }

    private String itemText(Collection<Item> items) {
        if (items == null || items.isEmpty()) {
            return "-";
        }
        return items.stream()
                .map(item -> item.getAttribute() != null ? item.getAttribute().name() : item.toString())
                .sorted()
                .reduce((a, b) -> a + " + " + b)
                .orElse("-");
    }

    private double metric(AssociationRule rule, String name) {
        try {
            return safeMetric(rule.getNamedMetricValue(name));
        } catch (Exception ignored) {
            return 0d;
        }
    }

    private String suggestion(String premise, String consequence, double confidence, double lift) {
        String target = consequence == null ? "" : consequence;
        String strength = confidence >= 0.75 || lift >= 1.5 ? "nên ưu tiên" : "có thể";
        if (target.contains("Dịch vụ:") || target.contains("Nhóm dịch vụ:")) {
            return "Khi gặp nhóm khách có " + premise + ", lễ tân " + strength + " gợi ý " + consequence + ".";
        }
        if (target.contains("Phụ thu:")) {
            return "Nhóm khách có " + premise + " thường đi kèm " + consequence + "; quản lý nên theo dõi để tư vấn trước và giảm phát sinh.";
        }
        if (target.contains("Doanh thu:")) {
            return "Luật này giúp nhận diện nhóm giao dịch có " + consequence + " để cân nhắc combo hoặc khuyến mãi phù hợp.";
        }
        return "Có thể dùng luật này để thiết kế combo, khuyến mãi hoặc kịch bản tư vấn phù hợp.";
    }

    private String explanation(String premise, String consequence, double confidence) {
        String subject = naturalSubject(premise);
        String result = naturalResult(consequence);
        return subject + " thường " + result + " (" + Math.round(confidence * 100.0) + "% trong dữ liệu đã chọn).";
    }

    private String naturalSubject(String premise) {
        if (premise == null || premise.isBlank()) {
            return "Nhóm giao dịch này";
        }
        String text = premise
                .replace("Khách: ", "khách ")
                .replace("Loại phòng: ", "đặt ")
                .replace("Thời lượng: ", "lưu trú ")
                .replace("Kiểu đặt: ", "thuộc kiểu ")
                .replace("Hình thức thuê: ", "thuê ")
                .replace(" + ", ", ");
        if (!text.toLowerCase(Locale.ROOT).startsWith("khách")) {
            text = "Nhóm khách/giao dịch có " + text;
        } else {
            text = Character.toUpperCase(text.charAt(0)) + text.substring(1);
        }
        return text;
    }

    private String naturalResult(String consequence) {
        if (consequence == null || consequence.isBlank()) {
            return "có xu hướng tương tự";
        }
        String text = consequence;
        text = text.replace("Doanh thu: Cao", "tạo doanh thu cao");
        text = text.replace("Doanh thu: Trung bình", "tạo doanh thu trung bình");
        text = text.replace("Dịch vụ: ", "dùng dịch vụ ");
        text = text.replace("Nhóm dịch vụ: F&B", "dùng dịch vụ F&B");
        text = text.replace("Nhóm dịch vụ: Giặt ủi", "dùng dịch vụ giặt ủi");
        text = text.replace("Nhóm dịch vụ: Spa", "dùng dịch vụ spa");
        text = text.replace("Phụ thu: ", "phát sinh phụ thu ");
        text = text.replace("Tài sản hư hại: ", "phát sinh hư hại tài sản ");
        text = text.replace("Có giảm giá/khuyến mãi", "có sử dụng giảm giá/khuyến mãi");
        text = text.replace("Có hoàn tiền", "có phát sinh hoàn tiền");
        text = text.replace("Kết quả: Có vắng mặt", "có rủi ro vắng mặt");
        text = text.replace("Kết quả: Có hủy phòng", "có phát sinh hủy phòng");
        return text.replace(" + ", " và ");
    }

    private boolean isMeaningfulBusinessRule(AssociationRuleResult rule) {
        if (rule == null || rule.consequence() == null || rule.premise() == null) {
            return false;
        }
        if (!isActionableConsequence(rule.consequence())) {
            return false;
        }
        if (sameBusinessDimension(rule.premise(), rule.consequence())) {
            return false;
        }
        return rule.lift() > 1.0 && rule.confidence() < 0.999;
    }

    private boolean isActionableConsequence(String consequence) {
        return containsAny(consequence,
                "Dịch vụ:",
                "Phụ thu:",
                "Tài sản hư hại:",
                "Dịch vụ chiếm tỷ trọng cao",
                "Có giảm giá/khuyến mãi",
                "Có hoàn tiền",
                "Kết quả: Có vắng mặt",
                "Kết quả: Có hủy phòng");
    }

    private boolean sameBusinessDimension(String premise, String consequence) {
        String p = firstDimension(premise);
        String c = firstDimension(consequence);
        return !p.isBlank() && p.equals(c);
    }

    private String firstDimension(String itemText) {
        if (itemText == null || itemText.isBlank()) {
            return "";
        }
        String first = itemText.split("\\+")[0].trim();
        int idx = first.indexOf(':');
        return idx > 0 ? first.substring(0, idx).trim() : first;
    }

    private boolean isLowValueAlwaysTrueItem(String item) {
        if (item == null) {
            return true;
        }
        String normalized = item.trim();
        return normalized.equals("Có cọc")
                || normalized.equals("Có dịch vụ")
                || normalized.equals("Có phụ thu")
                || normalized.startsWith("Nhóm dịch vụ:")
                || normalized.equals("Nhóm dịch vụ: Khác")
                || normalized.equals("Doanh thu: Trung bình")
                || normalized.equals("Doanh thu: Thấp")
                || normalized.startsWith("Trạng thái phiếu:")
                || normalized.startsWith("Sức chứa:")
                || normalized.startsWith("Thanh toán:")
                || normalized.startsWith("Quốc tịch:");
    }

    private boolean containsAny(String value, String... tokens) {
        if (value == null) {
            return false;
        }
        for (String token : tokens) {
            if (value.contains(token)) {
                return true;
            }
        }
        return false;
    }

    private int countItems(List<AssociationTransaction> transactions) {
        Set<String> items = new LinkedHashSet<>();
        for (AssociationTransaction transaction : transactions) {
            items.addAll(transaction.items());
        }
        return items.size();
    }

    private String resolveAlgorithm(String algorithm) {
        if (algorithm != null && algorithm.toLowerCase(Locale.ROOT).contains("apriori")) {
            return ALGO_APRIORI;
        }
        return ALGO_FP_GROWTH;
    }

    private double safeMetric(double value) {
        return Double.isFinite(value) ? value : 0d;
    }

    private void validate(LocalDate from, LocalDate to, double minSupport, double minConfidence, double minLift, int maxRules) {
        if (from == null || to == null) {
            throw new ServiceException("Chọn khoảng thời gian phân tích.");
        }
        if (to.isBefore(from)) {
            throw new ServiceException("Ngày kết thúc phải sau ngày bắt đầu.");
        }
        if (minSupport <= 0 || minSupport > 1) {
            throw new ServiceException("Min support phải nằm trong khoảng 0-1.");
        }
        if (minConfidence <= 0 || minConfidence > 1) {
            throw new ServiceException("Min confidence phải nằm trong khoảng 0-1.");
        }
        if (minLift < 0) {
            throw new ServiceException("Min lift không được âm.");
        }
        if (maxRules <= 0) {
            throw new ServiceException("Số luật tối đa phải lớn hơn 0.");
        }
    }
}
