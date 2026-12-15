# Rental Room Management System

Ứng dụng Android hỗ trợ quản lý phòng trọ từ nhận phòng đến trả phòng. Tài liệu này mô tả giao diện, luồng thao tác và các quy ước chung để nhóm phát triển thống nhất.

> **Trạng thái hiện tại:** Project có 19 file màn hình placeholder và theme cơ bản. Ứng dụng vẫn mở màn hình Compose mẫu; điều hướng, các chức năng và dữ liệu bên dưới chưa được triển khai. Hai file HTML là bản thiết kế giao diện, không phải ứng dụng Android hoàn chỉnh.

## Phân công và vị trí code

Tất cả đường dẫn dưới đây tính từ `app/src/main/java/com/example/rentalapp/ui/`. Mỗi file có một composable placeholder; thay nội dung bằng màn hình thật khi bắt đầu làm. Tên thành viên được ghi theo phân công của nhóm.

| Người             | Vai trò và module                               | Màn hình / file Kotlin                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 |
| ----------------- | ----------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **An - 5 màn**    | Landlord: phòng và hợp đồng                     | [Danh sách](app/src/main/java/com/example/rentalapp/ui/landlord/rooms/RoomListScreen.kt), [thêm phòng](app/src/main/java/com/example/rentalapp/ui/landlord/rooms/AddRoomScreen.kt), [chi tiết](app/src/main/java/com/example/rentalapp/ui/landlord/rooms/RoomDetailsScreen.kt), [check-in](app/src/main/java/com/example/rentalapp/ui/landlord/rooms/CheckInScreen.kt), [check-out](app/src/main/java/com/example/rentalapp/ui/landlord/rooms/CheckOutScreen.kt)                                                                                                                       |
| **Nam - 4 màn**   | Landlord: dashboard, nội thất; Tenant: home     | [Dashboard](app/src/main/java/com/example/rentalapp/ui/landlord/dashboard/LandlordDashboardScreen.kt), [danh sách nội thất](app/src/main/java/com/example/rentalapp/ui/landlord/inventory/InventoryListScreen.kt), [thêm/sửa đồ vật](app/src/main/java/com/example/rentalapp/ui/landlord/inventory/InventoryItemFormScreen.kt), [Tenant Home](app/src/main/java/com/example/rentalapp/ui/tenant/home/TenantHomeScreen.kt)                                                                                                                                                              |
| **Cường - 5 màn** | Landlord: điện nước và hóa đơn; Tenant: hóa đơn | [Danh sách điện nước](app/src/main/java/com/example/rentalapp/ui/landlord/utilities/UtilitiesListScreen.kt), [nhập chỉ số](app/src/main/java/com/example/rentalapp/ui/landlord/utilities/UtilityReadingsScreen.kt), [danh sách hóa đơn](app/src/main/java/com/example/rentalapp/ui/landlord/bills/LandlordBillListScreen.kt), [chi tiết hóa đơn Landlord](app/src/main/java/com/example/rentalapp/ui/landlord/bills/LandlordBillDetailsScreen.kt), [hóa đơn Tenant](app/src/main/java/com/example/rentalapp/ui/tenant/bills/TenantBillDetailsScreen.kt)                                |
| **Khôi - 5 màn**  | Landlord và Tenant: sửa chữa                    | [Danh sách Landlord](app/src/main/java/com/example/rentalapp/ui/landlord/maintenance/LandlordMaintenanceListScreen.kt), [chi tiết/xử lý](app/src/main/java/com/example/rentalapp/ui/landlord/maintenance/MaintenanceDetailsScreen.kt), [báo cáo Landlord](app/src/main/java/com/example/rentalapp/ui/landlord/maintenance/LandlordReportIssueScreen.kt), [danh sách Tenant](app/src/main/java/com/example/rentalapp/ui/tenant/maintenance/TenantMaintenanceListScreen.kt), [báo hỏng Tenant](app/src/main/java/com/example/rentalapp/ui/tenant/maintenance/TenantReportIssueScreen.kt) |

### Phần dùng chung

**Phân công đề xuất: Nam phụ trách phần dùng chung**, bên cạnh 4 màn hình đã được phân công. Các thành viên còn lại sử dụng component chung và trao đổi với Nam khi cần thay đổi hoặc bổ sung.

| Phần việc                 | Người phụ trách | Nội dung                                                                                                                         |
| ------------------------- | --------------- | -------------------------------------------------------------------------------------------------------------------------------- |
| Thanh điều hướng          | **Nam**         | Tạo `AppTopBar`, `LandlordBottomBar`, `TenantBottomBar`; phối hợp kết nối callback với điều hướng.                               |
| Điều hướng ứng dụng       | **Nam**         | Thiết lập routes, `NavHost` và chuyển màn hình cho cả hai vai trò; phối hợp với người phụ trách từng module để nối các màn hình. |
| Component giao diện chung | **Nam**         | Tạo button, input, dropdown, card, badge, dialog và các trạng thái chung theo danh sách bên dưới.                                |
| Theme và icon             | **Nam**         | Thống nhất màu, kiểu chữ, kích thước và bộ icon dùng chung.                                                                      |
| Tích hợp màn hình         | **Cả nhóm**     | Mỗi người dùng component chung trong màn hình của mình và cung cấp callback hoặc route cần thiết cho Nam.                        |

- [ui/components](app/src/main/java/com/example/rentalapp/ui/components/): vị trí cho top bar, bottom bar, button, input và các component chung; hiện có `ScreenPlaceholder`.
- [ui/theme](app/src/main/java/com/example/rentalapp/ui/theme/): màu và kích thước theo thiết kế. Font hiện là font mặc định của Android; **Inter chưa được thêm**.
- [navigation](app/src/main/java/com/example/rentalapp/navigation/): nơi đặt routes và NavHost; chưa có điều hướng hoặc màn hình chọn vai trò.
- [data/model](app/src/main/java/com/example/rentalapp/data/model/) và [data/repository](app/src/main/java/com/example/rentalapp/data/repository/): nơi đặt model và xử lý dữ liệu sau khi nhóm thống nhất.
- Tên icon trong README là quy ước thiết kế; thư viện icon/vector assets chưa được thêm. Chưa có database, authentication hoặc backend.
- Khi cần dùng chung model hoặc component, thống nhất với cả nhóm trước khi thay đổi. Truyền callback giữa các màn hình; chưa coi các flow trong tài liệu là đã hoạt động.

## Nội dung

- [Công nghệ và chạy project](#công-nghệ-và-chạy-project)
- [Vai trò và điều hướng](#vai-trò-và-điều-hướng)
- [Luồng chủ trọ](#luồng-chủ-trọ--landlord)
- [Luồng người thuê](#luồng-người-thuê--tenant)
- [Quy ước chung](#quy-ước-chung)
- [Theo dõi công việc](#theo-dõi-công-việc)
- [Những việc cần thống nhất](#những-việc-cần-thống-nhất)

## Công nghệ và chạy project

- Android app sử dụng **Kotlin**, **Jetpack Compose** và **Material 3**.
- Cấu hình hiện tại: `minSdk 24`, `compileSdk 37`, `targetSdk 37`; Java source/target compatibility 11.
- Dùng **JDK 25** (Gradle daemon cấu hình trong `gradle/gradle-daemon-jvm.properties`); trong Android Studio chọn JDK 25 làm Gradle JDK.
- Bản thiết kế: [Landlord UI](ui1.html) và [Tenant UI](ui2.html). Mở file bằng trình duyệt để xem.

Để chạy project: mở thư mục project bằng Android Studio, cài Android SDK phù hợp với cấu hình Gradle, đồng bộ Gradle và chạy cấu hình `app` trên emulator hoặc thiết bị Android. Gradle wrapper, Android Gradle Plugin và SDK có thể cần phiên bản JDK phù hợp; kiểm tra thông báo đồng bộ của Android Studio nếu môi trường chưa sẵn sàng.

### Kiểm tra code trước khi push

```sh
./gradlew installGitHooks               # chạy một lần sau khi clone: cài pre-push hook
./gradlew ktlintFormat                  # tự động sửa định dạng code
./gradlew ktlintCheck detekt lint       # các bước kiểm tra mà hook chạy
./gradlew :lint-rules:test              # test cho các lint rule riêng của project
```

- Hook chạy `ktlintCheck detekt lint` trên code trong thư mục làm việc và chặn push nếu có lỗi. Trên Windows, hook chạy bằng `sh` đi kèm Git for Windows, không cần mở Git Bash.
- Hook cần JDK: dùng `JAVA_HOME` hoặc `java` trong `PATH`, nếu không có thì tìm JDK đi kèm Android Studio.
- Có thể bỏ qua hook bằng `git push --no-verify`, nên người review vẫn cần kiểm tra các lệnh trên đã pass trước khi approve.
- Text hiển thị đặt trong `strings.xml`; màu, `dp` và `sp` đặt trong `ui/theme`. Module `lint-rules` báo lỗi khi viết trực tiếp trong composable (trừ `@Preview`).
- Mỗi `@Suppress` hoặc lint `ignore` cần một comment giải thích lý do. Không dùng baseline.

## Vai trò và điều hướng

| Vai trò      | Chức năng                                                         |
| ------------ | ----------------------------------------------------------------- |
| **Landlord** | Quản lý phòng, lượt thuê, đồ vật, điện nước, hóa đơn và sửa chữa. |
| **Tenant**   | Xem thông tin phòng, hóa đơn, điện nước và gửi yêu cầu sửa chữa.  |

Quy tắc đề xuất: Tenant chỉ xem dữ liệu của phòng được liên kết; Landlord quản lý các phòng thuộc nhà trọ của mình. Cách đăng nhập và liên kết tài khoản cần được nhóm thống nhất.

### Bottom navigation

| Landlord    | Icon         | Tenant      | Icon         |
| ----------- | ------------ | ----------- | ------------ |
| Dashboard   | `House`      | Home        | `House`      |
| Rooms       | `DoorClosed` | Bills       | `CreditCard` |
| Utilities   | `Zap`        | Maintenance | `Wrench`     |
| Bills       | `CreditCard` | —           | —            |
| Maintenance | `Wrench`     | —           | —            |

- Nhấn một tab để mở màn hình chính tương ứng; tab đang chọn có icon và chữ màu xanh.
- Màn hình con dùng `ChevronLeft` để quay lại. Dòng mở chi tiết dùng `ChevronRight`.
- Nếu form đã sửa nhưng chưa lưu, đề xuất hỏi **Discard changes?**, với hai lựa chọn **Keep Editing** và **Discard**.

## Luồng chủ trọ — Landlord

### 1. Dashboard

Hiển thị số tiền đã thu / tổng cần thu trong tháng, số phòng chưa thanh toán, số phòng đang thuê và phòng trống, công việc cần xử lý, cùng biểu đồ điện tiêu thụ.

1. Landlord mở **Dashboard** để xem tổng quan.
2. Chọn một hóa đơn chưa thanh toán để mở **Bill Details**.
3. Chọn phòng chưa nhập chỉ số để mở **Utility Readings** của phòng.
4. Chọn đồ vật hư/mất để xem thông tin liên quan.

Các liên kết từ thẻ Dashboard là đề xuất bổ sung; cần triển khai điều hướng thực tế.

### 2. Rooms — Danh sách phòng

1. Chọn tab **Rooms** để xem danh sách phòng.
2. Lọc theo **All**, **Occupied** hoặc **Vacant**.
3. Chọn một phòng để mở **Room Details**.
4. Với phòng trống, hiển thị hành động **Check In**; với phòng đang thuê, hiển thị thông tin người thuê và **Check Out**.

#### Add Room

1. Chọn **Add Room**.
2. Nhập `Room number`, `Floor`, `Area (m²)`, `Monthly rent (VND)` và `Description / Amenities`.
3. Chọn **Save Room**. Kiểm tra mã phòng bắt buộc và không trùng trong cùng nhà trọ; tầng và giá thuê bắt buộc; diện tích nếu nhập phải lớn hơn 0; giá thuê không âm.
4. Nếu hợp lệ, lưu phòng với trạng thái **Vacant**, thông báo thành công và trở về danh sách hoặc mở chi tiết phòng.
5. Nếu có lỗi, giữ dữ liệu đã nhập và hiển thị lỗi tại field tương ứng.

#### Room Details

Hiển thị mã phòng, tầng, trạng thái, người thuê, ngày bắt đầu thuê, tiền cọc và tình trạng thanh toán. Các mục **Inventory**, **Utilities**, **Bills** và **Maintenance** dẫn đến dữ liệu tương ứng của phòng.

### 3. Check-in — Nhận phòng

Đường đi: **Rooms → Room Details của phòng trống → Check In**.

1. Nhập **Full name**, **Phone number**, **National ID** và **Check-in date**.
2. Nhập **Initial electricity reading**, **Initial water reading** và **Security deposit**.
3. Chọn **Confirm Check-in**. Kiểm tra các trường bắt buộc; chỉ số và tiền cọc không âm; phòng phải đang trống.
4. Khi lưu thành công, tạo lượt thuê, ghi chỉ số ban đầu và tiền cọc, gắn thông tin người thuê với phòng, chuyển phòng sang **Occupied** và cập nhật Dashboard.
5. Cách liên kết thông tin người thuê với tài khoản đăng nhập Tenant cần được thiết kế bổ sung.

### 4. Check-out — Trả phòng

Đường đi: **Rooms → Room Details → Check Out**.

1. Kiểm tra phòng, người thuê, ngày bắt đầu và ngày trả phòng.
2. Kiểm tra tình trạng từng đồ vật: **Good**, **Damaged** hoặc **Lost**.
3. Nhập chỉ số điện và nước cuối cùng; ứng dụng hiển thị mức tiêu thụ và chi phí.
4. Kiểm tra tiền cọc, các khoản chưa thanh toán và chi phí sửa chữa đã thống nhất.
5. Chọn **Confirm Check-out**, đọc nội dung xác nhận và chọn **Confirm**.
6. Lưu quyết toán, kết thúc lượt thuê, chuyển phòng sang **Vacant**, giữ lịch sử và cập nhật Dashboard.

```text
Electricity usage = Final electricity reading − Previous electricity reading
Water usage       = Final water reading − Previous water reading
Utility cost      = Electricity usage × Electricity rate + Water usage × Water rate
Settlement balance = Deposit − Confirmed unpaid charges − Agreed deductions
```

Số dư dương là tiền hoàn cho người thuê; số dư âm là số tiền còn phải thu. Không trừ lại khoản đã thanh toán. Cần phân biệt chi phí chủ trọ chịu và người thuê chịu; không tự động trừ mọi chi phí sửa chữa vào tiền cọc.

### 5. Inventory — Đồ vật

Đường đi: **Rooms → Room Details → Inventory**.

1. Danh sách hiển thị ảnh, tên, số lượng và tình trạng đồ vật.
2. Chọn **Add Item**, nhập `Item name`, `Quantity`, `Condition` và ảnh nếu có; đề xuất thêm `Owner` và `Notes`.
3. Chọn **Save Item**. Tên bắt buộc, số lượng là số nguyên lớn hơn 0, tình trạng bắt buộc.
4. Chọn một đồ vật để mở **Edit Item**, cập nhật và chọn **Save Changes**.
5. Khi cập nhật thành công, danh sách và thông tin liên quan được cập nhật.

Nhóm nên thống nhất thêm thao tác xóa, xác nhận xóa và cách lưu lịch sử khi đồ vật đã liên quan đến sửa chữa hoặc trả phòng.

### 6. Utilities — Điện và nước

1. Chọn tab **Utilities** để xem tháng hiện tại, số phòng đã nhập chỉ số và danh sách từng phòng.
2. Chọn một phòng. Màn hình hiển thị chỉ số cũ và cho nhập chỉ số điện, nước mới.
3. Tự tính mức tiêu thụ, chi phí từng loại và tổng tiền; hiển thị lịch sử tiêu thụ nếu có.
4. Chọn **Save Readings**. Chỉ số mới không thấp hơn chỉ số cũ, trừ khi có quy trình xử lý thay công tơ; đơn giá không âm.
5. Lưu một bản ghi cho mỗi phòng/kỳ; nếu đã có bản ghi thì mở chế độ chỉnh sửa. Cập nhật dữ liệu hóa đơn và các màn hình liên quan.

```text
Usage = Current reading − Previous reading
Cost  = Usage × Rate
Total utility cost = Electricity cost + Water cost
```

Đề xuất bổ sung màn hình **Utility Rates** và lưu đơn giá áp dụng theo từng kỳ để thay đổi giá mới không làm thay đổi lịch sử.

### 7. Bills — Hóa đơn

1. Chọn tab **Bills** để xem tháng, tổng tiền chưa thu và danh sách hóa đơn.
2. Lọc theo **All**, **Unpaid** hoặc **Paid**.
3. Chọn hóa đơn để xem tháng, phòng, trạng thái và các khoản rent, electricity, water, internet, parking, cleaning và khoản khác nếu có.
4. Sau khi kiểm tra đã nhận tiền, Landlord chọn **Mark as Paid** và xác nhận.
5. Lưu thời điểm xác nhận, chuyển hóa đơn thành **Paid** và cập nhật dữ liệu của cả hai vai trò.

```text
Bill total = Rent + Electricity + Water + Internet + Parking + Cleaning + Other charges
```

QR/chuyển khoản không tự xác nhận giao dịch trong flow này. Chức năng tạo hóa đơn, cấu hình các khoản phí và quy tắc sửa hóa đơn đã thanh toán cần được nhóm chốt thêm.

### 8. Maintenance — Sửa chữa

1. Chọn tab **Maintenance** để xem yêu cầu theo phòng, mô tả, trạng thái và chi phí nếu có.
2. Chọn một yêu cầu để xem **Maintenance Details**.
3. Cập nhật **Status** (`Pending` / `Completed`), **Actual cost** và **Resolution notes**.
4. Chọn **Update Request**; khi lưu thành công, Tenant thấy trạng thái mới.

**Landlord tạo yêu cầu:** chọn **Report Issue** → chọn phòng, đồ vật/hạng mục, tình trạng → nhập chi phí dự kiến và mô tả → chọn **Save Report**. Yêu cầu mới có trạng thái **Pending**.

Phân biệt `Estimated cost` và `Actual cost`; khi chưa có giá trị hiển thị **Not specified**, không tự hiểu là 0. Quy định rõ phạm vi của tổng chi phí hiển thị và người chịu từng khoản.

## Luồng người thuê — Tenant

### 1. Home

1. Tenant mở **Home** để xem phòng, tầng, tên, tiền cọc, hóa đơn hiện tại và trạng thái thanh toán.
2. Xem điện, nước và biểu đồ tiêu thụ; xem tóm tắt các yêu cầu sửa chữa.
3. Chọn **View Bill** để mở **Bills**, hoặc **Report Issue** để mở form gửi yêu cầu.

### 2. Bills

1. Chọn **Bills** để xem hóa đơn hiện tại, chi tiết từng khoản và các tháng trước.
2. Xem QR, ngân hàng, số tài khoản, chủ tài khoản và nội dung chuyển khoản.
3. Chuyển khoản bằng ứng dụng ngân hàng hoặc ví điện tử; có thể nhập thông tin thủ công khi cần.
4. Hóa đơn tiếp tục là **Unpaid** cho đến khi Landlord xác nhận đã nhận tiền; sau đó hiển thị **Paid**.

Đề xuất thêm **Copy Account Number**, **Copy Transfer Note**, thông báo sao chép thành công và trạng thái khi chưa có thông tin ngân hàng.

### 3. Maintenance

1. Chọn **Maintenance** để xem các yêu cầu của phòng mình: đồ vật, mô tả, trạng thái và chi phí nếu có.
2. Chọn **Report Issue** từ Home hoặc danh sách Maintenance.
3. Phòng tự động điền; chọn **Item / Category**, nhập **Description**.
4. Chọn **Submit Request**. Nếu hợp lệ, tạo yêu cầu **Pending**, hiển thị ở cả Tenant và Landlord, sau đó báo thành công.
5. Khi Landlord cập nhật, Tenant thấy trạng thái mới. Đề xuất có lựa chọn **Other** nếu không tìm thấy hạng mục.

## Quy ước chung

### Ngôn ngữ và thuật ngữ

Toàn bộ text giao diện dùng **English**; tên riêng và nội dung người dùng nhập giữ nguyên. Tiêu đề màn hình và nút dùng Title Case; nút bắt đầu bằng động từ. Error message ngắn, rõ và đặt gần field liên quan.

| Tiếng Việt                    | Thuật ngữ thống nhất         |
| ----------------------------- | ---------------------------- |
| Chủ trọ / người thuê          | Landlord / Tenant            |
| Phòng đang thuê / phòng trống | Occupied / Vacant            |
| Nhận phòng / trả phòng        | Check-in / Check-out         |
| Tiền đặt cọc                  | Security deposit             |
| Đồ vật                        | Inventory item               |
| Điện nước / chỉ số            | Utilities / Utility readings |
| Hóa đơn / trạng thái          | Bill / Paid / Unpaid         |
| Yêu cầu sửa chữa              | Maintenance request          |
| Chưa xử lý / đã xử lý         | Pending / Completed          |
| Tốt / hư / mất                | Good / Damaged / Lost        |

### Màu sắc

Các mã màu lấy từ hai bản thiết kế HTML. Đưa vào theme dùng chung khi triển khai.

| Token                 | Màu       | Sử dụng                           |
| --------------------- | --------- | --------------------------------- |
| `Primary`             | `#1A5EC4` | Header, nút chính, item đang chọn |
| `PrimaryLight`        | `#A4C4F4` | Biểu đồ, điểm nhấn phụ            |
| `AppBackground`       | `#EDF3FA` | Nền ứng dụng                      |
| `CardBackground`      | `#FFFFFF` | Card, input, navigation           |
| `SubCardBackground`   | `#F8FAFD` | Nền phụ                           |
| `ThumbnailBackground` | `#DCE8F8` | Nền thumbnail                     |
| `TextPrimary`         | `#0F172A` | Chữ chính                         |
| `TextSecondary`       | `#64748B` | Chữ phụ                           |
| `TextPlaceholder`     | `#94A3B8` | Placeholder                       |
| `BorderLight`         | `#EDF2F7` | Đường phân cách                   |
| `InputBorder`         | `#CBD5E1` | Viền input                        |

| Badge                      | Background | Text      |
| -------------------------- | ---------- | --------- |
| Warning / Pending / Unpaid | `#FEF3C7`  | `#92400E` |
| Success / Paid / Completed | `#DCFCE7`  | `#166534` |
| Error / Lost               | `#FEE2E2`  | `#991B1B` |

### Font và kích thước

Thiết kế dùng **Inter**. Các giá trị `dp` và `sp` sau là quy ước Android đề xuất; khung HTML `390 × 844 px` chỉ là tham chiếu, UI cần thích ứng nhiều kích thước màn hình.

| Thành phần                            | Kích thước đề xuất                 |
| ------------------------------------- | ---------------------------------- |
| Screen title                          | `20sp`, bold                       |
| Section title                         | `16sp`, semibold                   |
| Body / button                         | `14sp`, regular / semibold         |
| Caption / badge                       | `12sp`                             |
| Số tiền nổi bật                       | `24sp`, bold                       |
| Screen padding / khoảng cách card     | `16dp`                             |
| Khoảng cách label và input            | `8dp`                              |
| Card / input / button radius          | `20dp` / `12dp` / `14dp`           |
| Header / bottom navigation tham chiếu | `64dp` / `68dp`                    |
| Icon thường / chevron                 | `24dp` / `20dp`                    |
| Primary button                        | Cao `48dp`, full width khi phù hợp |
| Input thông thường                    | Cao `56dp`                         |
| Vùng chạm                             | Tối thiểu `48 × 48dp`              |

Primary button nền xanh, chữ trắng; secondary button là thao tác phụ; destructive button dành cho thao tác có tính phá hủy. Cần có trạng thái disabled, pressed và loading. Input có trạng thái default, focused và error; keyboard phù hợp kiểu dữ liệu.

### Icon

Thống nhất dùng một bộ icon cùng kiểu nét; tên tham chiếu theo Lucide. Chọn thư viện Android hoặc vector assets tương ứng khi triển khai.

| Chức năng                | Icon                                           |
| ------------------------ | ---------------------------------------------- |
| Back / detail / dropdown | `ChevronLeft` / `ChevronRight` / `ChevronDown` |
| Home                     | `House`                                        |
| Rooms                    | `DoorClosed`                                   |
| Utilities                | `Zap`                                          |
| Bills                    | `CreditCard`                                   |
| Maintenance              | `Wrench`                                       |

Icon không có nhãn cần `contentDescription` phù hợp, ví dụ `Go back`.

### Component dùng lại

**Nam phụ trách xây dựng và duy trì các component sau.** Đây là danh sách dự kiến, chưa phải các component đã được triển khai.

| Component đề xuất                              | Mục đích                            |
| ---------------------------------------------- | ----------------------------------- |
| `AppTopBar`                                    | Tiêu đề, back và action trên header |
| `LandlordBottomBar`, `TenantBottomBar`         | Điều hướng theo vai trò             |
| `PrimaryButton`, `SecondaryButton`             | Nút dùng chung                      |
| `AppTextField`, `AppDropdown`                  | Nhập và chọn dữ liệu                |
| `InfoCard`, `SummaryCard`                      | Hiển thị dữ liệu và thống kê        |
| `StatusBadge`                                  | Hiển thị trạng thái theo màu        |
| `ListItemRow`, `FilterChipRow`                 | Danh sách và lọc                    |
| `ConfirmationDialog`                           | Xác nhận thanh toán, trả phòng, xóa |
| `EmptyState`, `LoadingIndicator`, `ErrorState` | Các trạng thái chung                |

### Đặt tên Kotlin

| Thành phần              | Quy tắc            | Ví dụ                                |
| ----------------------- | ------------------ | ------------------------------------ |
| Class / Composable      | `PascalCase`       | `RoomViewModel`, `RoomDetailsScreen` |
| Biến / hàm              | `camelCase`        | `roomNumber`, `calculateBillTotal()` |
| Boolean                 | `is`, `has`, `can` | `isLoading`, `hasError`              |
| Hằng số                 | `UPPER_SNAKE_CASE` | `MAX_ROOM_NAME_LENGTH`               |
| Enum value              | `UPPER_SNAKE_CASE` | `OCCUPIED`, `UNPAID`                 |
| Package                 | chữ thường         | `ui.rooms`, `data.repository`        |
| String resource / route | `snake_case`       | `room_details_title`, `room_details` |
| Callback                | `on` + action      | `onRoomClick`, `onSaveRoomClick`     |

| Ý nghĩa                   | Tên biến                                                  | Ý nghĩa           | Tên biến                             |
| ------------------------- | --------------------------------------------------------- | ----------------- | ------------------------------------ |
| Mã phòng / số phòng       | `roomId`, `roomNumber`                                    | Tầng / giá thuê   | `floorNumber`, `monthlyRent`         |
| Người thuê                | `tenantId`, `tenantName`                                  | Tiền cọc          | `securityDeposit`                    |
| Ngày nhận / trả           | `checkInDate`, `checkOutDate`                             | Đồ vật            | `itemId`, `itemName`                 |
| Số lượng / tình trạng     | `quantity`, `itemCondition`                               | Hóa đơn           | `billingMonth`, `billTotal`          |
| Chỉ số điện cũ / mới      | `previousElectricityReading`, `currentElectricityReading` | Giá / tiền điện   | `electricityRate`, `electricityCost` |
| Chỉ số nước cũ / mới      | `previousWaterReading`, `currentWaterReading`             | Giá / tiền nước   | `waterRate`, `waterCost`             |
| Trạng thái hóa đơn        | `paymentStatus`                                           | Yêu cầu sửa chữa  | `requestId`, `maintenanceStatus`     |
| Chi phí dự kiến / thực tế | `estimatedCost`, `actualCost`                             | Đang tải / có lỗi | `isLoading`, `hasError`              |

### Kiến trúc và thư mục đề xuất

`Repository → ViewModel → UiState → Screen`: Repository lấy/lưu dữ liệu; ViewModel xử lý; UiState chứa dữ liệu cho UI; Screen hiển thị và phát callback. Không truyền `NavController` vào từng component nhỏ; truyền callback điều hướng.

```text
com.example.rentalapp/
├── data/                 # model, repository, data source
├── navigation/           # routes, nav host
├── ui/
│   ├── components/       # component dùng chung
│   ├── theme/            # color, typography, dimensions
│   ├── landlord/         # dashboard, rooms, inventory, utilities, bills, maintenance
│   └── tenant/           # home, bills, maintenance
└── MainActivity.kt
```

Đây là cấu trúc đề xuất, chưa phản ánh đầy đủ thư mục hiện tại. Không copy component chung giữa các module hoặc đặt toàn bộ màn hình trong `MainActivity.kt`.

### Dữ liệu và trạng thái

- Dùng enum hoặc kiểu dữ liệu thống nhất cho room, payment, maintenance và item condition; map sang text hiển thị qua string resources.
- Lưu tiền VND bằng số nguyên phù hợp, ví dụ `Long`; tránh `Float`/`Double` cho tiền. Quy định cách làm tròn cho đơn giá hoặc số đo thập phân.
- Định dạng hiển thị đề xuất: `3,574,500 VND`, ngày `dd/MM/yyyy`, kỳ hóa đơn `MM/yyyy`. Lưu ngày bằng kiểu dữ liệu ngày phù hợp, không dùng chuỗi hiển thị làm dữ liệu gốc.
- UI text đưa vào `strings.xml`; không hard-code lặp lại ở nhiều màn hình.
- Xử lý **loading**, **success**, **empty**, **error**, **saving** và **validation error**. Khi đang lưu, tránh nhấn gửi nhiều lần; khi lỗi, giữ dữ liệu đã nhập và cho thử lại.

## Theo dõi công việc

Nhóm dùng **GitHub Issues** để quản lý công việc:

1. **Tạo issue** cho mỗi màn hình, chức năng, lỗi hoặc công việc kỹ thuật, và assign cho người phụ trách theo bảng phân công ở trên.
2. **Tạo branch** từ `main` theo dạng `<số-issue>-mo-ta-ngan`, ví dụ `42-tenant-report-issue`. Việc thiết lập, công cụ hoặc tài liệu không có issue dùng `chore/<mo-ta-ngan>`.
3. **Mở PR** vào `main`; mô tả PR có sẵn template. Ghi `Closes #42` để issue tự đóng khi PR được merge, và hoàn thành checklist trong template.

## Những việc cần thống nhất

1. Đăng nhập, phân quyền, tạo tài khoản và liên kết Tenant với phòng.
2. Backend/database, đồng bộ dữ liệu giữa vai trò và quyền truy cập.
3. Tạo hóa đơn tự động hay thủ công; thời điểm tạo; nhập và sửa các khoản phí.
4. Cài đặt đơn giá điện nước theo kỳ, xử lý thay công tơ và sửa chỉ số cũ.
5. Thanh toán thủ công, lịch sử xác nhận và quy tắc sửa hóa đơn đã thanh toán.
6. Quyền sở hữu đồ vật; xóa đồ vật; chi phí sửa chữa và người chịu chi phí.
7. Quy tắc quyết toán khi trả phòng, xử lý tiền cọc và khoản nợ.
8. Lưu ảnh, quyền camera/thư viện và nhu cầu thông báo.

## Bổ sung: Đồng bộ dữ liệu giữa các module

Phần này cụ thể hóa các luồng và phân công đã mô tả ở trên. Đây là **yêu cầu tích hợp và đề xuất**, không có nghĩa là các màn hình đã kết nối hoặc đã có database. Các nội dung được ghi là cần thống nhất vẫn phải được cả nhóm quyết định trước khi triển khai.

Phạm vi dự án hiện tại **không lưu hình ảnh trong app**. Các đề cập trước đây về ảnh trong luồng Inventory và mục cần thống nhất về lưu ảnh, camera/thư viện là nội dung tham khảo ban đầu; không triển khai phần lưu hình ảnh. Nhu cầu thông báo vẫn là nội dung cần nhóm thống nhất.

### Dữ liệu và điều hướng dùng chung

- Mỗi phòng cần có `roomId` để liên kết dữ liệu và truyền khi mở màn hình theo phòng. `roomNumber` là số phòng hiển thị; không dùng số phòng thay cho mã định danh khi kết nối dữ liệu.
- Đề xuất mỗi lượt thuê có `rentalId`, gắn với `roomId`, để phân biệt lượt thuê hiện tại với các lượt đã kết thúc. Nhóm thống nhất kiểu ID và cấu trúc model trước khi sử dụng chung.
- Inventory, Utilities, Bills và Maintenance đọc dữ liệu theo đúng `roomId`; dữ liệu thuộc một lượt thuê cần liên kết đúng lượt thuê theo thiết kế dữ liệu được nhóm thống nhất.
- Các màn hình liên quan đọc cùng nguồn dữ liệu được chia sẻ thông qua repository; không duy trì các bản sao độc lập rồi xem như đã đồng bộ.
- Theo phân công phần dùng chung, **Nam** phối hợp thiết lập route và NavHost; người phụ trách mỗi module cung cấp màn hình, tham số và callback cần thiết. Điều hướng chỉ được xem là hoàn tất khi truyền đúng phòng và mở đúng dữ liệu.
- Việc chọn database/backend, phân quyền, liên kết tài khoản Tenant và cách đồng bộ giữa các vai trò vẫn theo mục **Những việc cần thống nhất** ở trên.

### Các thao tác và phần cần cập nhật

| Thao tác | Người phụ trách và phối hợp | Dữ liệu hoặc trạng thái sau khi lưu thành công | Màn hình hoặc module cần cập nhật |
| --- | --- | --- | --- |
| Thêm phòng | An | Tạo phòng với trạng thái `Vacant`; kiểm tra số phòng không trùng trong cùng nhà trọ. | Room List; Dashboard cập nhật tổng số phòng và số phòng trống. |
| Sửa thông tin phòng — đề xuất bổ sung | An; phối hợp cả nhóm về model | Cập nhật đúng phòng; vẫn kiểm tra dữ liệu theo quy tắc Add Room. | Room List, Room Details và các màn hình hiển thị thông tin phòng đọc dữ liệu mới. |
| Tìm kiếm phòng — đề xuất bổ sung | An | Tìm theo số phòng hoặc tên người thuê; kết hợp với bộ lọc All / Occupied / Vacant. | Room List; không làm thay đổi dữ liệu phòng. |
| Xóa phòng — đề xuất bổ sung | An; cả nhóm thống nhất quy tắc xóa và lịch sử | Đề xuất xác nhận trước khi xóa và không cho xóa phòng đang thuê; cần làm rõ cách xử lý phòng đã có lịch sử và dữ liệu liên quan trước khi triển khai. | Room List, Dashboard và các dữ liệu liên quan theo quy tắc nhóm chốt. |
| Check In | An; phối hợp Nam và Cường | Tạo lượt thuê, gắn người thuê, lưu tiền cọc và chỉ số ban đầu, chuyển phòng sang `Occupied`. | Room List, Room Details, Dashboard và Utilities; Tenant Home khi việc liên kết tài khoản đã được thiết kế. |
| Cập nhật đồ vật | Nam | Lưu đồ vật và tình trạng của đúng phòng. | Inventory; thông tin liên quan trong Room Details và Check Out. |
| Lưu chỉ số điện nước | Cường | Lưu chỉ số của đúng phòng/kỳ; áp dụng đơn giá theo quy tắc nhóm thống nhất. | Utilities, Bills và các màn hình hiển thị dữ liệu liên quan. |
| Cập nhật hoặc xác nhận thanh toán hóa đơn | Cường | Lưu nội dung hoặc trạng thái thanh toán của đúng hóa đơn. | Bills Landlord, Bills Tenant, Room Details và Dashboard theo dữ liệu liên quan. |
| Cập nhật yêu cầu sửa chữa | Khôi | Lưu trạng thái, chi phí và ghi chú của đúng yêu cầu. | Maintenance Landlord/Tenant; thông tin liên quan trong Room Details và Check Out. |
| Check Out | An; phối hợp Nam, Cường và Khôi | Lưu quyết toán, kết thúc lượt thuê, giữ lịch sử và chuyển phòng sang `Vacant`. | Room List, Room Details, Dashboard và lịch sử liên quan; thông tin Tenant theo thiết kế liên kết tài khoản. |

Các mục sửa, tìm kiếm và xóa phòng là đề xuất bổ sung cho phần việc của An, chưa phải khẳng định đã được triển khai. Cảnh báo **Discard changes?** khi thoát form có thay đổi cũng thực hiện theo quy ước đã nêu trong phần điều hướng.

### Checklist tích hợp Check Out

| Bước | Phần chịu trách nhiệm | Yêu cầu |
| --- | --- | --- |
| Xác định lượt thuê | An — Rooms | Kiểm tra đúng phòng đang thuê và lượt thuê hiện tại. |
| Kiểm tra đồ vật | Nam — Inventory; An hiển thị trong Check Out | Lấy đồ vật của đúng phòng; kiểm tra tình trạng Good, Damaged hoặc Lost. |
| Chốt chỉ số cuối | Cường — Utilities; An sử dụng trong Check Out | Đối chiếu chỉ số trước và chỉ số cuối; tính mức tiêu thụ và chi phí theo quy tắc điện nước được thống nhất. |
| Kiểm tra khoản chưa thanh toán | Cường — Bills | Chỉ tính các khoản chưa thanh toán đã xác nhận; tránh tính trùng chi phí điện nước đã nằm trong hóa đơn. |
| Kiểm tra khoản khấu trừ | Khôi — Maintenance; An hiển thị trong Check Out | Chỉ đưa khoản đã thống nhất do người thuê chịu vào quyết toán; không tự trừ mọi chi phí sửa chữa. |
| Xác nhận và lưu | An — Rooms; phối hợp các module liên quan | Hiển thị tiền cọc, khoản chưa thanh toán, khoản khấu trừ và số dư; yêu cầu xác nhận trước khi hoàn tất. |
| Cập nhật sau lưu | An; phối hợp Nam | Kết thúc lượt thuê, giữ lịch sử, chuyển phòng sang Vacant và cập nhật Dashboard. |

Số dư và ý nghĩa hoàn tiền/thu thêm thực hiện theo công thức trong phần **Check-out** ở trên. Khi triển khai lưu trữ, cần thiết kế để lưu quyết toán, kết thúc lượt thuê và cập nhật trạng thái phòng cùng thành công hoặc báo lỗi để thử lại; không hiển thị hoàn tất khi chỉ một phần được lưu.

### Bàn giao và kiểm tra tích hợp

Mỗi người khi bàn giao màn hình hoặc mở PR cần ghi: dữ liệu/ID đầu vào, callback hoặc route cần kết nối, dữ liệu được tạo hay cập nhật, module phụ thuộc, trạng thái dùng dữ liệu mẫu hay dữ liệu chung, và các bước kiểm tra.

Cả nhóm kiểm tra tối thiểu các luồng: thêm phòng → Dashboard cập nhật; Check In → phòng Occupied và có chỉ số đầu kỳ; cập nhật hóa đơn → trạng thái nhất quán trên các màn hình liên quan; cập nhật sửa chữa → Tenant thấy trạng thái mới; Check Out → quyết toán đúng, phòng Vacant và lịch sử vẫn còn. Các luồng phụ thuộc tài khoản Tenant hoặc database chỉ được đánh dấu hoàn tất sau khi những phần đó được triển khai và kiểm tra.
