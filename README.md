# Rental Room Management System

Ứng dụng Android hỗ trợ quản lý phòng trọ từ nhận phòng đến trả phòng. Tài liệu này mô tả giao diện, luồng thao tác và các quy ước chung để nhóm phát triển thống nhất.

> **Trạng thái hiện tại** — [MainActivity.kt](app/src/main/java/com/example/rentalapp/MainActivity.kt) mở [RentalWorkspace.kt](app/src/main/java/com/example/rentalapp/ui/landlord/rooms/RentalWorkspace.kt). Các màn hình Landlord trong luồng này dùng chung SQLite trên **một thiết bị**. Chưa có đăng nhập, liên kết tài khoản Tenant hoặc đồng bộ giữa nhiều thiết bị.
>
> Dashboard, Rooms, Utilities, Bills, Maintenance, Inventory, Check-out và Rental History đều dùng chung database. Tenant View là **demo một thiết bị**: Landlord chọn phòng đang thuê; các màn hình Tenant đọc bill và maintenance theo đúng lượt thuê được chọn. Đây không phải đăng nhập hoặc cơ chế phân quyền.
>
> SQLite v4 nâng cấp tuần tự từ v1, v2 hoặc v3. V4 thêm cấu hình chuyển khoản và lịch sử thay công tơ. Khi xóa đồ vật có lịch sử sửa chữa hoặc quyết toán, app giữ bản ghi và đánh dấu ngừng sử dụng.
>
> Xem [Đồng bộ dữ liệu giữa các module](#đồng-bộ-dữ-liệu-giữa-các-module) để nối màn hình mới, xác định ID cần truyền và kiểm tra dữ liệu sau khi lưu.

## Phân công và vị trí code

Bảng dưới đây giữ phân công 19 màn hình theo thiết kế. Các màn hình có package riêng theo module; [RentalWorkspace.kt](app/src/main/java/com/example/rentalapp/ui/landlord/rooms/RentalWorkspace.kt) điều phối Landlord và Tenant demo. [RentalPanels.kt](app/src/main/java/com/example/rentalapp/ui/landlord/rooms/RentalPanels.kt) giữ các panel dùng trong luồng phòng; trả phòng dùng [SettlementForm.kt](app/src/main/java/com/example/rentalapp/ui/landlord/rooms/SettlementForm.kt).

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

- [Component dùng chung](app/src/main/java/com/example/rentalapp/ui/components/README.md) gồm thanh điều hướng, nút, ô nhập, dropdown, badge, các trạng thái màn hình và hộp thoại bỏ thay đổi.
- [ui/theme](app/src/main/java/com/example/rentalapp/ui/theme/): màu và kích thước theo thiết kế. App dùng Inter Regular và SemiBold, kèm [giấy phép OFL](app/src/main/assets/inter-license.txt).
- [Navigation](app/src/main/java/com/example/rentalapp/navigation/) khai báo route trong `Page.kt`. `RentalWorkspace` dùng Navigation Compose với `NavHost` bắt đầu ở Dashboard. Route Tenant lưu cả ID phòng và ID lượt thuê.
- [Model](app/src/main/java/com/example/rentalapp/data/model/) và [repository](app/src/main/java/com/example/rentalapp/data/repository/) chứa các kiểu dữ liệu và thao tác đọc ghi. Khi đổi model hoặc component dùng chung, hãy thống nhất với nhóm trước.
- App sử dụng Material Icons. Tên icon trong README là quy ước thiết kế.

## Nội dung

- [Công nghệ và chạy project](#công-nghệ-và-chạy-project)
- [Đồng bộ dữ liệu giữa các module](#đồng-bộ-dữ-liệu-giữa-các-module)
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

Các mục dưới đây mô tả cả chức năng đã tích hợp và mục tiêu thiết kế. Bảng [Dữ liệu theo module](#dữ-liệu-theo-module) ghi rõ phạm vi đang chạy.

### 1. Dashboard

Dashboard lấy Occupied/Vacant, bill, khoản chưa thanh toán, missing utility readings và đồ vật hư/mất từ SQLite. Tổng tháng chỉ xét bills có kỳ hiện tại thuộc rental đang hoạt động; collected là tổng bill Paid, total due là tổng bill hiện tại (Paid và Unpaid). Rental đã kết thúc không bị tính như khoản phải thu hiện tại. Biểu đồ điện cộng usage đã tính được từ readings của các rental trong lịch sử và chỉ vẽ tháng có dữ liệu; dữ liệu thiếu không bị thay bằng 0.

1. Landlord mở **Dashboard** để xem tổng quan.
2. Chọn một hóa đơn chưa thanh toán để mở **Bill Details**.
3. Chọn phòng chưa nhập chỉ số để mở **Utility Readings** của phòng.
4. Chọn đồ vật hư/mất để xem thông tin liên quan.

Các liên kết trên Dashboard mở bill chưa thanh toán, utility reading đang thiếu và Inventory item hư/mất tương ứng.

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

Hiển thị mã phòng, tầng, trạng thái, người thuê, ngày bắt đầu thuê, tiền cọc và tình trạng thanh toán. **Inventory**, **Utilities**, **Bills** và **Maintenance** mở theo `roomId`. Nút Back trở về màn hình vừa mở trước đó.

Chọn **Rental History → View Settlement** để xem từng lượt thuê đã kết thúc, chỉ số, đơn giá, đồ vật và các khoản quyết toán. Lịch sử nhập từ JSON chỉ hiển thị những trường đã lưu trước đây.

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
Settlement balance = Deposit − Utility cost − Unpaid bills − Agreed deductions
```

Số dư dương là tiền hoàn cho người thuê, số dư âm là số tiền còn phải thu. Phần điện nước cuối chỉ tính từ lần ghi gần nhất hoặc từ chỉ số Check In nếu chưa ghi lần nào. Xem [Quy tắc quyết toán](#quy-tắc-quyết-toán) để tránh tính trùng.

### 5. Inventory — Đồ vật

Đường đi: **Rooms → Room Details → Inventory**.

1. Danh sách đọc đồ vật theo `roomId`; Check Out lưu tình trạng kiểm tra vào settlement của đúng lượt thuê.
2. Chọn **Add Item**, nhập `Item name`, `Quantity`, `Condition`, `Owner` và `Notes`. Phạm vi hiện tại không lưu hình ảnh.
3. Chọn **Save Item**. Tên bắt buộc, số lượng là số nguyên lớn hơn 0, tình trạng bắt buộc.
4. Chọn một đồ vật để mở **Edit Item**, cập nhật và chọn **Save Changes**.
5. Khi cập nhật thành công, danh sách và các màn hình liên quan được cập nhật.
6. **Delete Item** yêu cầu xác nhận. Item chưa được request sửa chữa hoặc settlement tham chiếu sẽ bị xóa; nếu đã có lịch sử, nó được deactivated và vẫn giữ để lịch sử cũ không mất.

### 6. Utilities — Điện và nước

1. Chọn tab **Utilities** để xem tháng hiện tại, số phòng đã nhập chỉ số và danh sách từng phòng.
2. Chọn một phòng. Màn hình hiển thị chỉ số cũ và cho nhập chỉ số điện, nước mới.
3. Tự tính mức tiêu thụ, chi phí từng loại và tổng tiền; hiển thị lịch sử tiêu thụ nếu có.
4. Chọn **Save Readings**. Chỉ số mới không thấp hơn chỉ số cũ, trừ khi có quy trình xử lý thay công tơ; đơn giá không âm.
5. Lưu một bản ghi cho mỗi lượt thuê và kỳ. Có thể sửa chỉ số kỳ hiện tại hoặc vào **History → Edit Readings** cho kỳ cũ của lượt thuê đang hoạt động. Khi lưu, ứng dụng cập nhật cả chỉ số và hóa đơn trong cùng giao dịch.

```text
Usage = Current reading − Previous reading
Cost  = Usage × Rate
Total utility cost = Electricity cost + Water cost
```

Màn hình **Rates** lưu tariff theo kỳ bắt đầu áp dụng; readings và settlement giữ nguyên đơn giá đã dùng. **History** hiển thị readings theo từng lượt thuê riêng, tránh trộn người thuê cũ và mới. Để thay công tơ, chọn **Replace Electricity Meter** hoặc **Replace Water Meter**, nhập chỉ số cuối của máy cũ và chỉ số đầu của máy mới theo thứ tự thay. Nhập chỉ số hiện tại trên máy cuối cùng. Mức tiêu thụ là tổng các đoạn không âm. Sửa kỳ cũ giữ ngày, đơn giá và phí đã lưu, đồng thời tính lại kỳ kế tiếp nếu chỉ số đầu kỳ thay đổi. Không sửa lượt thuê đã kết thúc hoặc kỳ ảnh hưởng đến hóa đơn đã thu.

### 7. Bills — Hóa đơn

1. Chọn **Bills** để xem hóa đơn theo phòng, người thuê và kỳ. Mở từ **Room Details** để lọc theo phòng.
2. Kiểm tra tiền thuê, điện nước và tổng tiền. Hóa đơn của lượt thuê đã kết thúc được xem cùng lịch sử.
3. Sau khi nhận tiền, Landlord chọn **Mark as Paid** và xác nhận. Ứng dụng lưu thời điểm xác nhận và cập nhật trạng thái trong Room Details và Dashboard.

Danh sách hỗ trợ **All / Unpaid / Paid**, tổng tiền chưa thu và lọc theo phòng. Với hóa đơn hiện hành chưa thanh toán, Landlord có thể thêm phí Internet, Parking, Cleaning hoặc Other. Mỗi khoản được lưu cùng bill và kỳ; thay đổi tariff không sửa bill cũ. Hóa đơn Paid hoặc đã vào settlement không cho thêm phí.

```text
Bill total = Rent + Electricity + Water + Internet + Parking + Cleaning + Other charges
```

Ứng dụng không tự xác nhận thanh toán qua QR hoặc chuyển khoản. Quy tắc tạo hóa đơn khi ghi chỉ số đang được dùng: một bill cho mỗi rental/kỳ, ghi lại cùng kỳ cập nhật utilities nếu bill chưa Paid. Hóa đơn chưa trả đã vào quyết toán có nhãn **In Settlement** và được loại khỏi tổng Unpaid. Phí được nhập trực tiếp vào bill; chưa có danh mục phí mặc định theo phòng hoặc tự áp phí định kỳ.

### 8. Maintenance — Sửa chữa

1. Chọn tab **Maintenance** để xem yêu cầu theo phòng, mô tả, trạng thái và chi phí nếu có.
2. Chọn một yêu cầu để xem **Maintenance Details**.
3. Cập nhật **Status** (`Pending` / `Completed`), **Actual cost** và **Resolution notes**.
4. Chọn **Update Request** để cập nhật danh sách Maintenance, chi tiết phòng và Tenant demo.

**Landlord tạo yêu cầu:** chọn **Report Issue** → chọn phòng, đồ vật/hạng mục, tình trạng → nhập chi phí dự kiến và mô tả → chọn **Save Report**. Yêu cầu mới có trạng thái **Pending**.

Phân biệt `Estimated cost` và `Actual cost`; khi chưa có giá trị hiển thị **Not specified**, không tự hiểu là 0. Quy định rõ phạm vi của tổng chi phí hiển thị và người chịu từng khoản.

## Luồng người thuê — Tenant

Landlord mở **Tenant View** từ Dashboard và chọn một phòng Occupied. Lựa chọn được giữ trong state của navigation. Nếu rental không còn hoạt động, Tenant demo hiển thị trạng thái tương ứng và cho chọn phòng khác. Các tab Home, Bills, Maintenance cùng có nút **Landlord** để quay lại. Đây chỉ là trải nghiệm demo trên cùng thiết bị; chưa có đăng nhập hay phân quyền.

### 1. Home

1. Tenant Home đọc phòng, tenant, tiền cọc, bill hiện tại, readings và maintenance từ SQLite cho rental được chọn.
2. Biểu đồ chỉ hiển thị lịch sử điện có readings đủ căn cứ; các màn hình hỗ trợ loading, empty và error/retry.
3. Chọn **View Bill** để mở **Bills**, hoặc **Report Issue** để mở form gửi yêu cầu.

### 2. Bills

1. Chọn **Bills** để xem hóa đơn hiện tại, chi tiết từng khoản và các tháng trước.
2. Landlord mở **Bills → Payment Settings** để lưu ngân hàng, số tài khoản (4–34 chữ số) và chủ tài khoản trên thiết bị. Tenant xem và sao chép thông tin ở hóa đơn Unpaid. Nếu chưa cấu hình, app hướng dẫn liên hệ chủ trọ.
3. Chuyển khoản bằng ứng dụng ngân hàng hoặc ví điện tử; có thể nhập thông tin thủ công khi cần.
4. Hóa đơn tiếp tục là **Unpaid** cho đến khi Landlord xác nhận đã nhận tiền; sau đó hiển thị **Paid**.

Hỗ trợ **Copy Account Number**/**Copy Transfer Note** khi có dữ liệu. Trạng thái Paid chỉ đổi sau khi Landlord xác nhận.

### 3. Maintenance

1. Chọn **Maintenance** để xem các yêu cầu của phòng mình: đồ vật, mô tả, trạng thái và chi phí nếu có.
2. Chọn **Report Issue** từ Home hoặc danh sách Maintenance.
3. Phòng tự động điền; chọn **Item / Category**, nhập **Description**.
4. Chọn **Submit Request**. Nếu hợp lệ, tạo yêu cầu **Pending**, hiển thị ở cả Tenant và Landlord, sau đó báo thành công.
5. Khi Landlord cập nhật, Tenant demo thấy trạng thái mới. Yêu cầu được lọc theo rental ID, không hiển thị request của người thuê cũ trong cùng phòng.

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

**Nam phụ trách xây dựng và duy trì các component sau.** Bảng này là danh sách mục tiêu. Xem [danh sách component hiện có](app/src/main/java/com/example/rentalapp/ui/components/README.md) trước khi tạo component mới.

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
2. Backend, đồng bộ giữa các thiết bị và quyền truy cập của hai vai trò. Bản hiện tại dùng SQLite cục bộ.
3. Tạo hóa đơn tự động hay thủ công; thời điểm tạo; nhập và sửa các khoản phí.
4. Xác nhận quy tắc sửa chỉ số và thay công tơ đã triển khai trong mục Utilities.
5. Thanh toán thủ công, lịch sử xác nhận và quy tắc sửa hóa đơn đã thanh toán.
6. Quyền sở hữu đồ vật; xóa đồ vật; chi phí sửa chữa và người chịu chi phí.
7. Quy tắc quyết toán khi trả phòng, xử lý tiền cọc và khoản nợ.
8. Nhu cầu thông báo. Lưu ảnh và quyền camera/thư viện nằm ngoài phạm vi hiện tại.

## Đồng bộ dữ liệu giữa các module

### Nguồn dữ liệu chung

[RentalRepository.kt](app/src/main/java/com/example/rentalapp/data/repository/RentalRepository.kt) quản lý file `rental.db` trong `context.noBackupFilesDir`. Mỗi thiết bị có database riêng. Các thành viên nhận cùng schema và dữ liệu mẫu qua source code. Dữ liệu nhập trên máy của một người chỉ có trên máy đó.

1. Dùng `RentalRepository.shared(context)` và truyền cùng instance cho các ViewModel. `RentalWorkspaceModel` gọi `load()` khi khởi tạo hoặc thử lại.
2. Quan sát `repository.snapshots` để lấy [RentalSnapshot](app/src/main/java/com/example/rentalapp/data/repository/RentalSnapshot.kt). Sau mỗi giao dịch thành công, repository phát trạng thái mới cho các màn hình đang theo dõi.
3. Gửi thao tác ghi về repository qua callback. Chỉ báo thành công sau khi lưu xong. Không duy trì bản sao JSON hoặc danh sách mẫu riêng để hiển thị trong luồng này.

> **Điều hướng và nguồn dữ liệu** — JSON chỉ dùng cho bước nhập dữ liệu cũ. [DataModule.kt](app/src/main/java/com/example/rentalapp/di/DataModule.kt) nối `RoomNumberRepository`, `RoomItemRepository`, `MaintenanceRepository`, `TenantRoomRepository` và `PropertyRepository` vào dữ liệu SQLite. `RentalWorkspaceModel` gọi `load()` khi mở app. Tenant demo chọn phòng Occupied từ picker; lựa chọn được giữ trong navigation state và `DemoTenantRoomRepository` chỉ phát rental ID khi lượt thuê còn hoạt động.

### Khởi tạo và dữ liệu mẫu

[RentalDatabase.kt](app/src/main/java/com/example/rentalapp/data/repository/RentalDatabase.kt) tạo bảng theo [rental_schema.sql](app/src/main/assets/rental_schema.sql) và [rental_v4.sql](app/src/main/assets/rental_v4.sql) khi mở database lần đầu.

- **Đã có dữ liệu cũ** — nhập phòng và lịch sử từ `rooms-v1.json` hoặc bản sao lưu `.bak`, giữ nguyên ID phòng và giữ lại file cũ. Các lần mở sau đọc SQLite. Những yêu cầu sửa chữa chỉ từng tồn tại trong RAM không thể khôi phục sau khi tiến trình cũ kết thúc.
- **Cài mới** — khởi tạo tám phòng mẫu. Chỉ gắn dữ liệu demo cho phòng khớp mẫu gốc ở các trường ngoài ID và chưa có lịch sử. Trùng số phòng không đủ để gán hóa đơn hay yêu cầu sửa chữa.
- **Định danh** — `roomId` giữ nguyên khi đổi số phòng. Mỗi lần Check In tạo một `rentalId` mới. Một phòng chỉ có tối đa một lượt thuê đang hoạt động. Tra cứu dữ liệu người thuê theo lượt thuê để tránh chuyển nợ sang người thuê tiếp theo.

### Dữ liệu theo module

| Module và người phối hợp | Dữ liệu SQLite | Thao tác và kết quả trong luồng hiện tại |
| --- | --- | --- |
| Rooms và Dashboard · An, Nam | `rooms`, `rentals`, view `room_status` | `saveRoom` thêm hoặc sửa phòng. Room List hỗ trợ tìm kiếm và lọc. `deleteRoom` chỉ xóa sau xác nhận khi phòng không còn lượt thuê, lịch sử, đồ vật hay yêu cầu sửa chữa. Dashboard đọc lại số phòng từ cùng nguồn. |
| Check In · An | `rentals`, `rooms` | `checkIn` lưu người thuê, ngày nhận, tiền cọc và chỉ số đầu kỳ. `active(roomId)` trả về lượt thuê đang hoạt động. |
| Inventory · Nam, An | `inventory` | Room Details đọc item đang active. Form thêm/sửa có validation. Xóa item chưa liên kết sẽ xóa vật lý; item có liên kết repair/settlement được deactivate, giữ nguyên lịch sử. |
| Utilities · Cường, An | `rates`, `readings`, `bills` | `recordReading(rentalId, date, meters)` lưu chỉ số và cập nhật hóa đơn của đúng lượt thuê/kỳ. Rates lưu kỳ hiệu lực; History tách dữ liệu theo rental ID. |
| Bills · Cường, An | `bills`, `bill_charges`, view `room_status` | `forRoom(roomId)` lấy hóa đơn phòng. `confirmPayment(billId)` ghi thời điểm. Phí thêm gắn trực tiếp vào bill/kỳ; bill Paid không cho sửa phí. |
| Maintenance · Khôi, An | `repairs`, `inventory` | `addRequest` gắn request với phòng và lượt thuê đang hoạt động. `updateRequest` lưu status, chi phí và ghi chú. Tenant demo lọc bằng `observeRequestsForRental(roomId,rentalId)`. |
| Check Out và Rental History · An cùng các module | `settlements`, `settlement_lines`, `rentals`, `inventory`, `rooms` | `charges(roomId, date)` lấy dữ liệu quyết toán. `checkOut` lưu kết quả và chuyển phòng sang Vacant. `receipts[rentalId]` trả về chứng từ của đúng lượt thuê. |

### Quy tắc quyết toán

- **Đơn giá mẫu** hiện là 3.500 VND/kWh và 18.000 VND/m³. Bảng `rates` xác định kỳ bắt đầu áp dụng. Bản ghi chỉ số và chứng từ quyết toán giữ đơn giá đã dùng.
- **Hóa đơn** được tạo khi ghi chỉ số nếu lượt thuê chưa có hóa đơn trong kỳ. Ghi lại cùng kỳ chỉ thay phần điện nước. Hóa đơn đã thanh toán bị khóa. Hiện ứng dụng tính tiền thuê tháng và điện nước, chưa chia tiền thuê theo ngày.
- **Khoản phải thu** gồm hóa đơn chưa thanh toán của lượt thuê hiện tại và điện nước phát sinh sau chỉ số gần nhất. Không cộng lại điện nước đã có trong hóa đơn.
- **Khấu trừ sửa chữa** chỉ áp dụng khi yêu cầu thuộc đúng lượt thuê, đã Completed và có chi phí thực tế. Nhập số tiền đã thỏa thuận với người thuê, tối đa bằng chi phí thực tế. Để trống nếu không khấu trừ. Đánh dấu Damaged hoặc Lost không tự trừ tiền cọc.
- **Xác nhận** kiểm tra lại dữ liệu trước khi ghi. Nếu hóa đơn vừa được thanh toán hoặc lượt thuê đã thay đổi, cần xem lại quyết toán. SQLite lưu chứng từ, chi tiết, tình trạng đồ vật, chỉ số cuối và ngày trả trong một giao dịch. Nếu có lỗi, toàn bộ giao dịch được hoàn tác.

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

Mở **Room Details → Rental History → View Settlement** để kiểm tra lại khoản hoàn cọc hoặc số tiền còn phải thu sau khi lưu.

### Bàn giao và kiểm tra tích hợp

Mỗi người khi bàn giao màn hình hoặc mở PR cần ghi: dữ liệu/ID đầu vào, callback hoặc route cần kết nối, dữ liệu được tạo hay cập nhật, module phụ thuộc, trạng thái dùng dữ liệu mẫu hay dữ liệu chung, và các bước kiểm tra.

Xem [hướng dẫn kiểm tra trên thiết bị](app/src/main/java/com/example/rentalapp/ui/landlord/rooms/ROOMS_INTEGRATION.md#kiểm-tra-trên-thiết-bị-dùng-thử) và hai bộ test [RentalLedgerTest.kt](app/src/test/java/com/example/rentalapp/data/model/RentalLedgerTest.kt), [RentalDatabaseTest.kt](app/src/androidTest/java/com/example/rentalapp/data/repository/RentalDatabaseTest.kt).

Các ô dưới đây dành cho nghiệm thu trên thiết bị. Test tự động nằm trong `RentalDatabaseTest` và `RentalRegressionTest`.

- [ ] Thêm phòng, đổi số phòng và kiểm tra cùng một phòng ở Dashboard, Utilities và Report Issue.
- [ ] Check In, ghi lại chỉ số hai lần trong cùng kỳ và kiểm tra chỉ có một hóa đơn.
- [ ] Xác nhận thanh toán, kiểm tra trạng thái ở Room Details và đảm bảo Check Out không tính lại hóa đơn đã thu.
- [ ] Tạo và hoàn tất yêu cầu sửa chữa, kiểm tra chỉ khoản đã thỏa thuận được trừ vào cọc.
- [ ] Check Out, mở lại ứng dụng, kiểm tra phòng Vacant và chứng từ. Check In người mới và kiểm tra hóa đơn, khấu trừ của lượt cũ không đi theo người mới.

Khi có tài khoản Tenant, kiểm tra thêm quyền truy cập theo phòng, trạng thái thanh toán và yêu cầu sửa chữa ở cả hai vai trò.
