# GUI migration target map (`main_mau` → `src`)

Canonical architecture and naming follow [implemented_plan.md](../implemented_plan.md) and [final.sql](final.sql). `main_mau` is reference-only for visuals and UX.

## Package conventions

| `main_mau` | `src` (target) |
|------------|----------------|
| `com.levitim.gui.dangnhap` | `com.levitim.controller.auth` |
| `com.levitim.gui.manhinhchinh` | `com.levitim.controller.shell` |
| `com.levitim.config.ViewRoutes` | `com.levitim.config.ViewRoutes` |
| `com.levitim.utils.*` (UI helpers) | `com.levitim.utils.*` |
| `com.levitim.service.XacThucService` | `com.levitim.services.AuthService` |

## Resource paths

| Source (`main_mau`) | Target (`src/main/resources`) |
|---------------------|--------------------------------|
| `resources/css/app.css` | `css/app.css` |
| `resources/fxml/dang_nhap.fxml` | `fxml/auth/LoginView.fxml` |
| `resources/fxml/dang_nhap_loading.fxml` | `fxml/auth/LoginLoadingView.fxml` |
| `resources/fxml/man_hinh_chinh.fxml` | `fxml/shell/MainShellView.fxml` |
| `resources/images/*` (if added later) | `images/*` |

Left login hero image was omitted (no PNGs in repo); gradient/CSS hero uses `.login-visual-decor`.

## Controller ↔ FXML

| FXML | Controller |
|------|------------|
| `fxml/auth/LoginView.fxml` | `com.levitim.controller.auth.LoginController` |
| `fxml/auth/LoginLoadingView.fxml` | `com.levitim.controller.auth.LoginLoadingController` |
| `fxml/shell/MainShellView.fxml` | `com.levitim.controller.shell.MainShellController` |
| `fxml/dashboard/DashboardHomeView.fxml` | *(none — static welcome)* |
| `fxml/booking/BookingView.fxml` | `com.levitim.controller.booking.BookingController` |

## Logic boundaries

- **Login / forgot password / OTP**: `LoginController` → `AuthService` → `UserAccountDAO` / `StaffDAO`; email via `EmailUtils` (configured from `application.properties` or `.env`).
- **Session**: `SessionManager` holds `UserAccount` after login.
- **Main shell navigation**: `MainShellController` loads feature FXML when available; otherwise placeholder label until modules are migrated.
- **Preload**: `MainApp.preloadView` + `LoginLoadingController` use `ViewRoutes.preloadAfterLogin()`.

## Deprecated / superseded in `src`

- `fxml/auth/ForgotPasswordView.fxml` — forgot flow is embedded in `LoginView.fxml` (same as `main_mau`).

## English naming verification

- Java packages/classes/methods/fields in migrated code use **English** identifiers (`LoginController`, `ViewRoutes`, `assertPasswordResetOtp`, `StaffDAO`, etc.).
- UI copy remains **Vietnamese** where appropriate for hotel staff (labels from `main_mau`).
- Domain terms align with **`docs/final.sql`**: `UserAccount`, `Staff`, `roleName`, `staffId`, etc.

## Booking / deposit follow-up

`BookingController` → `BookingService` → `DepositReceiptDAO`; DTOs under `com.levitim.dto.booking`. Route: `ViewRoutes.BOOKING_HUB`. Staged plan: [PAYMENT_MIGRATION_PHASES.md](PAYMENT_MIGRATION_PHASES.md) (legacy filename).
