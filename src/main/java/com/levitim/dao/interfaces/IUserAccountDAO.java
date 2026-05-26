package com.levitim.dao.interfaces;

import com.levitim.dto.admin.UserAccountTableRow;
import com.levitim.entities.UserAccount;

import java.sql.SQLException;
import java.util.List;

public interface IUserAccountDAO {

    UserAccount findByUsername(String username) throws SQLException;

    UserAccount findByStaffEmail(String email) throws SQLException;

    boolean updatePasswordHash(String username, String newPasswordHash) throws SQLException;

    List<UserAccountTableRow> listAllWithStaff() throws SQLException;

    void insertAccount(UserAccount account) throws SQLException;

    int updateAccountMeta(String accountId, String roleName, boolean isActive) throws SQLException;

    int deleteByAccountId(String accountId) throws SQLException;

    boolean existsUsername(String username) throws SQLException;

    int countByStaffId(String staffId) throws SQLException;

    boolean hasActiveAccountForStaff(String staffId) throws SQLException;
}
