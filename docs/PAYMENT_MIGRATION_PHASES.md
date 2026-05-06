# Payment module migration (staged)

Reference implementation: `main_mau/java/com/levitim/gui/phieudatphong/PhieuDatPhongController.java` (monolithic UI + PayOS/VietQR/cash paths).

## Principles (from `implemented_plan.md` + `docs/final.sql`)

- **Layering**: JavaFX controller → service → DAO; no direct DAO calls from controllers after migration.
- **Schema truth**: statuses and line types must match `Reservation`, `ReservationDetail`, `Invoice`, `InvoiceDetail`, `DepositReceipt`, `RefundReceipt`, etc.
- **English code**: new classes use English names aligned with SQL entities.

## Phase P1 — Extract payment orchestration

- Introduce `com.levitim.services.payment.CheckoutService` (or split `DepositService` / `CheckoutService`) owning:
  - deposit capture (cash / transfer),
  - final invoice persistence (`saveFinalInvoice` equivalent),
  - idempotent state transitions for reservation detail statuses.
- Move PayOS / VietQR HTTP and polling out of the controller into `com.levitim.services.payment.PayOsClient` (config via env/properties only).

## Phase P2 — Thin controller + view-model

- Replace inline business rules in `PhieuDatPhongController` with:
  - immutable DTOs for UI binding,
  - explicit commands (e.g. `FinalizeCheckoutCommand`) invoked from the controller.

## Phase P3 — Documents and reporting

- Wire invoice / receipt screens to English-named FXML under `src/main/resources/fxml/` and DAOs matching `final.sql` tables.
- Ensure `Invoice.reservationId` uniqueness (one final invoice per reservation).

## Phase P4 — Hardening

- Remove hardcoded staff/shift fallbacks; require valid `SessionManager` + operational `Shift` when schema mandates `createdByStaffId`.
- Secrets only in `.env` / environment — never in tracked `application.properties`.
