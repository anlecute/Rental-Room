# Tích hợp dữ liệu phòng

## Nguồn dữ liệu

Điểm vào của app là `RentalWorkspace`. Tất cả màn hình trong luồng này dùng
`RentalRepository.shared(context)`, với cùng một file SQLite `rental.db` trong
`context.noBackupFilesDir`. Database được tạo trên từng thiết bị khi chạy app lần đầu.
Các màn hình cần đọc `snapshots` sau khi `load()` thành công. Chỉ gọi `load()` khi khởi tạo
hoặc thử lại. Các thao tác ghi phát snapshot sau khi commit.

`MainActivity.kt` vẫn giữ hàm cũ `RoomsApp` để tránh sửa các đoạn tích hợp của thành viên
khác. Không gọi lại hàm này để mở màn hình riêng vì hàm đó vẫn dùng JSON và dữ liệu mẫu.
`DataModule` của Maintenance vẫn có các binding in-memory cũ. Trong luồng mới,
`RentalWorkspace` truyền repository SQLite cho các ViewModel hiện có qua constructor.
Khi nhóm chuyển sang NavHost hoặc dùng Hilt mặc định, cần nối ba interface
`MaintenanceRepository`, `RoomNumberRepository`, `RoomItemRepository` vào cùng instance
trên trước khi bỏ lớp tích hợp. Dùng binding cũ sẽ tạo hai nguồn dữ liệu độc lập.

## ID và thao tác

| Màn hình | Đầu vào và thao tác | Dữ liệu cần quan sát |
| --- | --- | --- |
| Rooms, Dashboard | `saveRoom`, `deleteRoom`, `checkIn` | `rooms`, `active(roomId)` |
| Room Details | `roomId` từ phòng được chọn | `inventory[roomId]`, `forRoom(roomId)`, `observeRequestsForRoom(roomId)` |
| Utilities | `recordReading(rentalId, date, meters)` | `readings[rentalId]`, `rates(date)`, `bills` |
| Bills | `confirmPayment(billId)` sau khi xác nhận đã thu tiền | `rooms.paymentStatus` của lượt thuê hiện tại |
| Maintenance | `addRequest`, `updateRequest` | Yêu cầu gắn với phòng và lượt thuê đang hoạt động khi tạo |
| Check Out | `charges(roomId, date)`, kiểm tra đồ vật, nhập khoản đã thỏa thuận, `checkOut` | `rentals`, `receipts[rentalId]`, `inventory`, `rooms` |

Số phòng có thể đổi. Chỉ dùng ID để liên kết. Khi thêm màn hình mới, truyền tham số và callback,
tránh tạo một repository riêng. Không sửa trực tiếp file SQLite trong lúc app đang chạy.

## Dữ liệu mẫu và quy tắc cần nhóm xác nhận

- Nếu đã có `rooms-v1.json`, lần khởi tạo đầu tiên nhập phòng và lịch sử, giữ nguyên UUID
  và giữ lại file cũ. Các lần sau chỉ đọc SQLite. Nếu không có file, dùng tám phòng mẫu.
- Chỉ ghép dữ liệu demo vào phòng khớp toàn bộ mẫu gốc và chưa có lịch sử.
  Dữ liệu từng nằm riêng trong RAM của phiên bản cũ không thể khôi phục sau khi process kết thúc.
- Đơn giá mẫu là 3.500 VND/kWh và 18.000 VND/m³. Bảng `rates` chứa kỳ bắt đầu áp dụng.
  Chỉ số tháng và quyết toán lưu lại đơn giá đã dùng. Khi chưa có hóa đơn cho kỳ,
  lưu chỉ số tạo hóa đơn tiền thuê và điện nước. Ghi lại cùng kỳ thay thế phần điện nước.
  Hóa đơn đã thanh toán bị khóa. Chưa hỗ trợ chia tiền thuê theo ngày hoặc thay công tơ.
- Chỉ tính phần tiêu thụ sau chỉ số gần nhất và các hóa đơn chưa trả của đúng lượt thuê.
  Cần xác nhận khoản khấu trừ với người thuê trước khi nhập, không vượt chi phí thực tế
  của yêu cầu đã hoàn tất. Sửa tình trạng đồ vật không tự phát sinh khoản trừ.
- Một giao dịch lưu quyết toán, chi tiết, tình trạng đồ vật, chỉ số cuối và ngày trả phòng.
  Lịch sử trước khi chuyển đổi không có chứng từ quyết toán chi tiết.
- Chưa có tài khoản Tenant hoặc đồng bộ giữa nhiều thiết bị. Các trang tổng quan, đồ vật
  và hóa đơn trong Rooms phục vụ tích hợp, chưa bao gồm toàn bộ chức năng riêng của từng module.

## Kiểm tra trên thiết bị dùng thử

1. Tạo phòng mới, đổi số phòng rồi xem phòng tại Utilities và Report Issue.
2. Check In với điện 100 và nước 20. Kiểm tra Dashboard tăng một phòng Occupied.
3. Ghi điện 110 và nước 21. Kiểm tra tiền điện nước 53.000 VND và lưu lại cùng kỳ chỉ có một hóa đơn.
4. Tạo yêu cầu sửa chữa, chuyển sang Completed với chi phí thực tế 20.000 VND.
5. Xác nhận hóa đơn đã thu. Kiểm tra Room Details chuyển thành Paid.
6. Check Out cùng ngày hoặc sau đó với điện 112, nước 21 và khoản khấu trừ đã thống nhất
   10.000 VND. Nếu không còn nợ khác, tiền hoàn bằng tiền cọc trừ 17.000 VND.
7. Mở lại app, kiểm tra phòng Vacant và chứng từ trong Rental History. Check In người mới
   và kiểm tra các chi phí cũ không đi theo lượt thuê mới.
