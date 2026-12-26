# RentalApp · Kết quả triển khai 26/12/2026

Phạm vi là bản SQLite trên một thiết bị ở `C:\AnLe\RentalApp`. Đã sửa source và cập nhật [README.md](README.md). **Chưa nghiệm thu trên Android, chưa có APK mới được xác minh.** Không sử dụng APK hay kết quả test trước lần sửa này làm bằng chứng.

## Checklist theo README

| Hạng mục | Trạng thái | Kết quả |
| --- | --- | --- |
| Dashboard, 5 tab Landlord và 3 tab Tenant | IMPLEMENTED | Navigation Compose 2.10.2, 28 destination gồm 19 màn hình nghiệp vụ và các luồng phụ. Dashboard là điểm bắt đầu. Back sử dụng back stack của NavHost. |
| Rooms, Check In, Check Out, Rental History | IMPLEMENTED | Thêm thao tác theo trạng thái vào danh sách phòng. Giữ kiểm tra và xác nhận quyết toán trong `SettlementForm`. Dùng một luồng SQLite và bỏ nhánh điều hướng JSON cũ. |
| Inventory và UI chung | IMPLEMENTED | Tái sử dụng InfoCard, SummaryCard, ListItemRow, FilterChipRow và ConfirmationDialog. Nối hộp thoại xóa, bỏ thay đổi và xác nhận trả phòng. |
| Theme | IMPLEMENTED | Đối chiếu màu, cỡ thanh điều hướng, khoảng cách và bán kính với ui1.html và ui2.html. Dùng Inter Regular và SemiBold từ Android Studio JBR trên máy, đính kèm SIL OFL 1.1. Chưa kiểm tra trực quan trên emulator. |
| Tenant Home, Bills, Maintenance | IMPLEMENTED | Chọn theo cặp roomId và rentalId. Trang chủ lọc yêu cầu theo lượt thuê đang hoạt động. Phiên cũ mất hiệu lực khi đổi người thuê. Từ chối gửi báo hỏng với rentalId đã hết hiệu lực. |
| Thanh toán | IMPLEMENTED | Mở **Landlord → Bills → Payment Settings**. Tên ngân hàng và chủ tài khoản có 2–100 ký tự, chứa chữ. Số tài khoản lưu dạng text gồm 4–34 chữ số để giữ số 0 đầu. Tenant xem thông tin khi hóa đơn chưa thanh toán. Vẫn cần chủ trọ xác nhận nhận tiền. |
| Utilities và lịch sử | IMPLEMENTED | Mở **Utilities → phòng → History → Edit Readings**. Khi thay máy, nhập chỉ số cuối máy cũ và đầu máy mới theo thứ tự. Hỗ trợ nhiều lần thay riêng cho điện và nước. Cộng mức tiêu thụ từng đoạn, từ chối số âm, đoạn giảm hoặc phép tính tràn. |
| Hóa đơn | IMPLEMENTED | Kỳ hiển thị MM/yyyy, lưu ISO yyyy-MM. Mỗi lượt thuê/kỳ có duy nhất một hóa đơn. Sửa lịch sử giữ ngày, đơn giá, tiền phòng và phí. Cập nhật kỳ kế tiếp nếu thay đổi mốc đầu. Hóa đơn đã thanh toán hoặc nằm trong quyết toán được bảo vệ. Khoản đã quyết toán được loại khỏi tổng chưa thu. |
| SQLite | IMPLEMENTED | Giữ các bước v1 → v2 → v3, thêm v4 để cả thiết bị đang chạy v3 nhận bảng payment_settings và meter_changes. Bật khóa ngoại, kiểm tra quan hệ sau nâng cấp. Ghi chỉ số, thay máy và cập nhật hóa đơn trong một transaction. |
| Kiểm tra chất lượng | IMPLEMENTED | Bỏ điều hướng và panel trùng, tách hàm đọc SQLite, dùng chung cách tính tiêu thụ, sửa lỗi mutable collection trong Compose, dùng stringResource và loại chuỗi thừa. Giữ các ngoại lệ Detekt cục bộ có lý do cho facade repository, điều phối màn hình và form quyết toán. |

Các quyết định triển khai cần lưu ý gồm cấu hình chuyển khoản dùng chung trên thiết bị, chỉ sửa kỳ có bản ghi trong lượt thuê đang hoạt động, và khóa sửa lịch sử nếu kỳ kế tiếp đã thanh toán. Ghi nhận thay công tơ ở màn hình chỉ số trước khi quyết toán. Tenant View là demo. Authentication, authorization, backend, đồng bộ nhiều thiết bị, phí định kỳ và thông báo nằm ngoài phạm vi lần này.

## Năm kịch bản bàn giao

Đã tạo hoặc mở rộng test trong [RentalDatabaseTest.kt](app/src/androidTest/java/com/example/rentalapp/data/repository/RentalDatabaseTest.kt). Các test dưới đây kiểm tra tầng dữ liệu dùng chung. Chưa chạy được instrumented tests, do đó giữ nguyên ô kiểm tra thủ công trong README.

| Luồng | Test | Trạng thái |
| --- | --- | --- |
| Thêm, đổi số phòng, đối chiếu nguồn phòng của Dashboard, Utilities và Report Issue | `renamedRoomAndBankDetailsAreSharedAcrossModules` | IMPLEMENTED |
| Ghi cùng kỳ hai lần, một reading và một bill | `checkoutIsAtomicAndDoesNotChargeTheNextTenant` | IMPLEMENTED |
| Thanh toán, từ chối báo giá cũ, trả phòng không tính lại bill | `paymentInvalidatesAnOpenQuoteAndSurvivesReopening` | IMPLEMENTED |
| Hoàn tất sửa chữa 20.000 VND, chỉ trừ 10.000 VND đã đồng ý | `checkoutIsAtomicAndDoesNotChargeTheNextTenant` | IMPLEMENTED |
| Mở lại app, kiểm tra chứng từ, nhận người mới và chặn báo hỏng từ phiên cũ | `checkoutIsAtomicAndDoesNotChargeTheNextTenant` | IMPLEMENTED |

Test Android bổ sung kiểm tra nâng cấp từng phiên bản, thay máy và sửa kỳ trước, khóa kỳ đã thanh toán, điều hướng qua Payment Settings và Tenant View sau khi tạo lại Activity. Các kiểm tra chạy trực tiếp trên JVM được ghi riêng bên dưới.

## Kết quả thực thi

| Kiểm tra | Trạng thái | Bằng chứng và giới hạn |
| --- | --- | --- |
| Kotlin và Compose compiler | VERIFIED | Kotlin 2.2.10, Compose compiler, JVM target 11, -Werror, exit 0. Biên dịch trực tiếp 160 file Kotlin gồm main, test, androidTest với thư viện cục bộ, android.jar trong Gradle cache và lớp R tạm sinh từ tài nguyên. Chưa kiểm tra sinh mã KSP/Hilt, liên kết APK hoặc cài đặt. |
| JUnit 4.13.2 trực tiếp | VERIFIED | 122/122 pass trong 8,943 giây. Gồm 4 test hồi quy cho thay máy và tràn số, cô lập phiên, cấu hình chuyển khoản, route và định dạng tháng. |
| SQLite trên máy | VERIFIED | Thử tạo mới và nâng cấp từ v1, v2, v3 bằng SQL trong source. Kiểm tra dữ liệu cũ, mở lại file, giới hạn duy nhất, thay thế bản ghi, cascade, integrity_check và foreign_key_check. Chưa chạy SQLiteOpenHelper trên Android. |
| ktlint CLI 1.8.0 | VERIFIED | `ktlint "app/src/**/*.kt" app/build.gradle.kts` trả exit 0. |
| Detekt CLI 2.0.0-alpha.6 | VERIFIED | Quét app/src với config của project và Compose rules, exit 0. Các task Gradle theo variant chưa chạy. |
| Android resources | VERIFIED | AAPT2 compile cho app/src/main/res thành công. Kiểm tra tĩnh 401 string, không có tên trùng hoặc tham chiếu thiếu. Chưa link resources. |
| Git | VERIFIED | `git diff --check HEAD` trả exit 0. Có cảnh báo chuyển đổi LF/CRLF trên Windows. |
| assembleDebug, testDebugUnitTest, ktlintCheck, detekt, lintDebug, assembleDebugAndroidTest và lint-rules:test qua Gradle | BLOCKED | Gradle không kết nối được daemon trước bước thực thi task. |
| connectedDebugAndroidTest và đối chiếu giao diện thực tế | BLOCKED | Không chạy được adb devices để xác định thiết bị. Không có kết quả kiểm thử UI hay migration trên Android. |

### Lệnh bị chặn

Chạy Gradle 9.6.0 từ bản phân phối wrapper đã có trên máy, với JDK 25 và `GRADLE_USER_HOME=C:\workspace\rental-gradle`. Môi trường hiện tại không hỗ trợ yêu cầu nâng quyền chạy lệnh.

```powershell
gradle.bat --offline --no-daemon --continue --console=plain :app:assembleDebug :app:testDebugUnitTest ktlintCheck detekt :app:lintDebug :app:assembleDebugAndroidTest :lint-rules:test
& 'C:\Users\An Le\AppData\Local\Android\Sdk\platform-tools\adb.exe' devices
```

- Gradle trả `Could not connect to the Gradle daemon.` Log lần cuối ở `C:\workspace\rental-gradle\daemon\9.6.0\daemon-19328.out.log`.
- ADB trả `An error occurred trying to start process 'C:\Users\An Le\AppData\Local\Android\Sdk\platform-tools\adb.exe' with working directory 'C:\AnLe\RentalApp'. Access is denied.`

## Git diff và danh sách file

Nhánh `cuong/landlord-bills-and-tenant-bills`, HEAD `6cd36c6`. Không commit, push hoặc thay đổi staging. File BillStatus.kt đã được stage xóa từ trước và vẫn giữ nguyên trạng thái.

- So với bản sao ngay trước lúc sửa, có **16 file mới và 37 file sửa** trong source, cấu hình và tài liệu, không xóa file nào. Hai font là file nhị phân. Báo cáo này là file mới thứ 17.
- `git diff HEAD --shortstat` gồm cả thay đổi của nhóm trước đó, ghi nhận **49 file tracked, +2.629 / −1.532 dòng**. Có 29 file chưa được Git theo dõi trong app/src, trong đó 13 đã có trước phiên này. Git diff mặc định không tính file untracked.
- Số dòng từng file bên dưới được so với bản sao đầu phiên, bỏ qua khác biệt ký tự xuống dòng.

### File tạo mới

| Đường dẫn tính từ thư mục dự án | Thay đổi |
| --- | --- |
| [app/src/androidTest/java/com/example/rentalapp/NavigationFlowTest.kt](app/src/androidTest/java/com/example/rentalapp/NavigationFlowTest.kt) | +36 / −0 |
| [app/src/main/assets/inter-license.txt](app/src/main/assets/inter-license.txt) | +82 / −0 |
| [app/src/main/assets/rental_v4.sql](app/src/main/assets/rental_v4.sql) | +18 / −0 |
| [app/src/main/java/com/example/rentalapp/data/model/MeterChange.kt](app/src/main/java/com/example/rentalapp/data/model/MeterChange.kt) | +34 / −0 |
| [app/src/main/java/com/example/rentalapp/data/model/PaymentSettings.kt](app/src/main/java/com/example/rentalapp/data/model/PaymentSettings.kt) | +10 / −0 |
| [app/src/main/java/com/example/rentalapp/data/repository/SqliteQueries.kt](app/src/main/java/com/example/rentalapp/data/repository/SqliteQueries.kt) | +19 / −0 |
| [app/src/main/java/com/example/rentalapp/navigation/Page.kt](app/src/main/java/com/example/rentalapp/navigation/Page.kt) | +40 / −0 |
| [app/src/main/java/com/example/rentalapp/ui/components/SharedCards.kt](app/src/main/java/com/example/rentalapp/ui/components/SharedCards.kt) | +123 / −0 |
| [app/src/main/java/com/example/rentalapp/ui/landlord/bills/PaymentSettingsScreen.kt](app/src/main/java/com/example/rentalapp/ui/landlord/bills/PaymentSettingsScreen.kt) | +86 / −0 |
| [app/src/main/java/com/example/rentalapp/ui/landlord/rooms/RentalWorkspaceModel.kt](app/src/main/java/com/example/rentalapp/ui/landlord/rooms/RentalWorkspaceModel.kt) | +40 / −0 |
| [app/src/main/java/com/example/rentalapp/ui/landlord/utilities/UtilityRateUi.kt](app/src/main/java/com/example/rentalapp/ui/landlord/utilities/UtilityRateUi.kt) | +5 / −0 |
| [app/src/main/java/com/example/rentalapp/ui/tenant/TenantDemoRoomUi.kt](app/src/main/java/com/example/rentalapp/ui/tenant/TenantDemoRoomUi.kt) | +3 / −0 |
| [app/src/main/res/font/inter_regular.otf](app/src/main/res/font/inter_regular.otf) | OTF |
| [app/src/main/res/font/inter_semibold.otf](app/src/main/res/font/inter_semibold.otf) | OTF |
| [app/src/main/res/values/rental_settings.xml](app/src/main/res/values/rental_settings.xml) | +23 / −0 |
| [app/src/test/java/com/example/rentalapp/data/model/RentalRegressionTest.kt](app/src/test/java/com/example/rentalapp/data/model/RentalRegressionTest.kt) | +82 / −0 |
| IMPLEMENTATION_REPORT.md | Báo cáo này |

### File chỉnh sửa

| Đường dẫn tính từ thư mục dự án | Thay đổi |
| --- | --- |
| [README.md](README.md) | +12 / −10 |
| [gradle/libs.versions.toml](gradle/libs.versions.toml) | +1 / −0 |
| [app/build.gradle.kts](app/build.gradle.kts) | +1 / −0 |
| [app/src/androidTest/java/com/example/rentalapp/data/repository/RentalDatabaseTest.kt](app/src/androidTest/java/com/example/rentalapp/data/repository/RentalDatabaseTest.kt) | +138 / −27 |
| [app/src/main/java/com/example/rentalapp/data/model/MaintenanceRequest.kt](app/src/main/java/com/example/rentalapp/data/model/MaintenanceRequest.kt) | +2 / −1 |
| [app/src/main/java/com/example/rentalapp/data/model/RentalLedger.kt](app/src/main/java/com/example/rentalapp/data/model/RentalLedger.kt) | +1 / −7 |
| [app/src/main/java/com/example/rentalapp/data/repository/DemoTenantRoomRepository.kt](app/src/main/java/com/example/rentalapp/data/repository/DemoTenantRoomRepository.kt) | +14 / −11 |
| [app/src/main/java/com/example/rentalapp/data/repository/RentalDatabase.kt](app/src/main/java/com/example/rentalapp/data/repository/RentalDatabase.kt) | +19 / −21 |
| [app/src/main/java/com/example/rentalapp/data/repository/RentalRepository.kt](app/src/main/java/com/example/rentalapp/data/repository/RentalRepository.kt) | +77 / −18 |
| [app/src/main/java/com/example/rentalapp/data/repository/RentalSnapshot.kt](app/src/main/java/com/example/rentalapp/data/repository/RentalSnapshot.kt) | +102 / −54 |
| [app/src/main/java/com/example/rentalapp/data/repository/SqlitePropertyRepository.kt](app/src/main/java/com/example/rentalapp/data/repository/SqlitePropertyRepository.kt) | +39 / −48 |
| [app/src/main/java/com/example/rentalapp/MainActivity.kt](app/src/main/java/com/example/rentalapp/MainActivity.kt) | +0 / −447 |
| [app/src/main/java/com/example/rentalapp/navigation/README.md](app/src/main/java/com/example/rentalapp/navigation/README.md) | +8 / −3 |
| [app/src/main/java/com/example/rentalapp/ui/bills/BillComponents.kt](app/src/main/java/com/example/rentalapp/ui/bills/BillComponents.kt) | +16 / −8 |
| [app/src/main/java/com/example/rentalapp/ui/components/DiscardChanges.kt](app/src/main/java/com/example/rentalapp/ui/components/DiscardChanges.kt) | +9 / −17 |
| [app/src/main/java/com/example/rentalapp/ui/components/README.md](app/src/main/java/com/example/rentalapp/ui/components/README.md) | +3 / −2 |
| [app/src/main/java/com/example/rentalapp/ui/landlord/bills/LandlordBillDetailsScreen.kt](app/src/main/java/com/example/rentalapp/ui/landlord/bills/LandlordBillDetailsScreen.kt) | +5 / −1 |
| [app/src/main/java/com/example/rentalapp/ui/landlord/bills/LandlordBillListScreen.kt](app/src/main/java/com/example/rentalapp/ui/landlord/bills/LandlordBillListScreen.kt) | +76 / −110 |
| [app/src/main/java/com/example/rentalapp/ui/landlord/bills/LandlordBillListViewModel.kt](app/src/main/java/com/example/rentalapp/ui/landlord/bills/LandlordBillListViewModel.kt) | +5 / −3 |
| [app/src/main/java/com/example/rentalapp/ui/landlord/bills/LandlordBillRowUi.kt](app/src/main/java/com/example/rentalapp/ui/landlord/bills/LandlordBillRowUi.kt) | +2 / −1 |
| [app/src/main/java/com/example/rentalapp/ui/landlord/inventory/InventoryItemFormScreen.kt](app/src/main/java/com/example/rentalapp/ui/landlord/inventory/InventoryItemFormScreen.kt) | +31 / −38 |
| [app/src/main/java/com/example/rentalapp/ui/landlord/rooms/RentalPanels.kt](app/src/main/java/com/example/rentalapp/ui/landlord/rooms/RentalPanels.kt) | +52 / −155 |
| [app/src/main/java/com/example/rentalapp/ui/landlord/rooms/RentalWorkspace.kt](app/src/main/java/com/example/rentalapp/ui/landlord/rooms/RentalWorkspace.kt) | +184 / −189 |
| [app/src/main/java/com/example/rentalapp/ui/landlord/rooms/RoomListScreen.kt](app/src/main/java/com/example/rentalapp/ui/landlord/rooms/RoomListScreen.kt) | +9 / −0 |
| [app/src/main/java/com/example/rentalapp/ui/landlord/rooms/ROOMS_INTEGRATION.md](app/src/main/java/com/example/rentalapp/ui/landlord/rooms/ROOMS_INTEGRATION.md) | +4 / −5 |
| [app/src/main/java/com/example/rentalapp/ui/landlord/rooms/SettlementForm.kt](app/src/main/java/com/example/rentalapp/ui/landlord/rooms/SettlementForm.kt) | +19 / −24 |
| [app/src/main/java/com/example/rentalapp/ui/landlord/utilities/UtilityHistoryScreen.kt](app/src/main/java/com/example/rentalapp/ui/landlord/utilities/UtilityHistoryScreen.kt) | +39 / −4 |
| [app/src/main/java/com/example/rentalapp/ui/landlord/utilities/UtilityRatesScreen.kt](app/src/main/java/com/example/rentalapp/ui/landlord/utilities/UtilityRatesScreen.kt) | +15 / −18 |
| [app/src/main/java/com/example/rentalapp/ui/landlord/utilities/UtilityReadingsScreen.kt](app/src/main/java/com/example/rentalapp/ui/landlord/utilities/UtilityReadingsScreen.kt) | +135 / −38 |
| [app/src/main/java/com/example/rentalapp/ui/tenant/bills/TenantBillDetailsViewModel.kt](app/src/main/java/com/example/rentalapp/ui/tenant/bills/TenantBillDetailsViewModel.kt) | +3 / −0 |
| [app/src/main/java/com/example/rentalapp/ui/tenant/home/TenantHomeViewModel.kt](app/src/main/java/com/example/rentalapp/ui/tenant/home/TenantHomeViewModel.kt) | +4 / −3 |
| [app/src/main/java/com/example/rentalapp/ui/tenant/maintenance/TenantReportIssueViewModel.kt](app/src/main/java/com/example/rentalapp/ui/tenant/maintenance/TenantReportIssueViewModel.kt) | +1 / −0 |
| [app/src/main/java/com/example/rentalapp/ui/tenant/TenantDemoRoomPicker.kt](app/src/main/java/com/example/rentalapp/ui/tenant/TenantDemoRoomPicker.kt) | +2 / −4 |
| [app/src/main/java/com/example/rentalapp/ui/theme/Dimensions.kt](app/src/main/java/com/example/rentalapp/ui/theme/Dimensions.kt) | +1 / −1 |
| [app/src/main/java/com/example/rentalapp/ui/theme/Type.kt](app/src/main/java/com/example/rentalapp/ui/theme/Type.kt) | +6 / −3 |
| [app/src/main/res/values/rental_ledger.xml](app/src/main/res/values/rental_ledger.xml) | +0 / −7 |
| [app/src/main/res/values/strings.xml](app/src/main/res/values/strings.xml) | +2 / −6 |
