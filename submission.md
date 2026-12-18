# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 08
- **Họ và tên:**Vũ Văn Đoàn
- **Lớp:**CNTT04
- **Link repository GitHub:**https://github.com/vvd-110106/HN-KS24-CNTT4_AIDD_Hackathon01
- **Hệ điều hành:** (Windows)
- **Phiên bản Java, Node.js:**

---

## 1. Tài liệu chuẩn bị trước khi giao việc cho agent (mục 4.5)

Ghi đường dẫn các tệp quy ước dự án, đặc tả và kế hoạch trong repository (giảng viên chấm trực tiếp trên các tệp này). Ghi rõ tệp và mục chứa quyết định của bạn về trường hợp buổi học bị rút ngắn do gia sư (mục 4.3):

```text
(Ghi tại đây)
```

---

## 2. Bằng chứng chạy thật – mục 4.1 (Thứ tự danh sách, lọc theo học viên, xác nhận buổi)

Ghi đầu vào và kết quả chạy thật: ca thành công và ca lỗi (VD: thứ tự các buổi ngày `2026-12-23`, lọc học viên 3, `studentId` sai, học viên không tồn tại, xác nhận buổi đã qua, xác nhận buổi không tồn tại).

```shell
# Kiểm thử API thật (curl) trên dữ liệu mẫu init.sql gốc (TUTORHUB_TODAY=2026-12-23)
curl -s http://localhost:8080/api/sessions
curl -s "http://localhost:8080/api/sessions?studentId=3"
curl -s "http://localhost:8080/api/sessions?status=CONFIRMED"
curl -s "http://localhost:8080/api/sessions?studentId=1&status=CONFIRMED"
curl -s -i "http://localhost:8080/api/sessions?studentId=abc"
curl -s -i "http://localhost:8080/api/sessions?studentId=0"
curl -s -i "http://localhost:8080/api/sessions?studentId=99"
curl -s -i "http://localhost:8080/api/sessions?status=INVALID&studentId=99"
curl -s -i -X POST http://localhost:8080/api/sessions/2/confirm
curl -s -i -X POST http://localhost:8080/api/sessions/2/confirm
curl -s -i -X POST http://localhost:8080/api/sessions/1/confirm
curl -s -i -X POST http://localhost:8080/api/sessions/19/confirm
curl -s -i -X POST http://localhost:8080/api/sessions/999/confirm
curl -s -i -X POST http://localhost:8080/api/sessions/abc/confirm
# Hồi quy đặt buổi POST /api/sessions
curl -s -i -X POST http://localhost:8080/api/sessions -H "Content-Type: application/json" -d '{"tutorId":2,"studentId":3,"sessionDate":"2026-12-31","startTime":"10:00","hours":1}'
curl -s -i -X POST http://localhost:8080/api/sessions -H "Content-Type: application/json" -d '{"tutorId":2,"studentId":4,"sessionDate":"2026-12-31","startTime":"14:00","hours":1}'
curl -s -i -X POST http://localhost:8080/api/sessions -H "Content-Type: application/json" -d '{"tutorId":4,"studentId":3,"sessionDate":"2026-12-31","startTime":"14:00","hours":1}'
curl -s -i -X POST http://localhost:8080/api/sessions -H "Content-Type: application/json" -d '{"tutorId":2,"studentId":1,"sessionDate":"2026-12-27","startTime":"10:00","hours":1}'
```

```text
[1. Kết quả API curl]
- GET /api/sessions (trước khi đổi trạng thái): HTTP 200, 22 buổi; riêng ngày 2026-12-23 đúng thứ tự:
  #1 (09:00-11:00, CONFIRMED) -> #3 (09:00-10:00, PENDING) -> #2 (18:00-20:00, PENDING)
  Ngày 2026-12-24: #21 (10:00) -> #4 (14:00) -> #6 (19:00); ngày 2026-12-21: #11 (16:00) -> #22 (19:00).
- GET /api/sessions?studentId=3: HTTP 200 -> #7, #3, #11, #19, #15 (giữ đúng thứ tự).
- GET /api/sessions?status=CONFIRMED: HTTP 200 -> #8, #5, #6, #1, #10.
- GET /api/sessions?studentId=1&status=CONFIRMED: HTTP 200 -> #5 (2026-12-26), #1 (2026-12-23).
- GET /api/sessions?studentId=abc: HTTP 400 -> {"error":"studentId must be a positive integer"}
- GET /api/sessions?studentId=0: HTTP 400 -> {"error":"studentId must be a positive integer"}
- GET /api/sessions?studentId=99: HTTP 404 -> {"error":"Student not found"}
- GET /api/sessions?status=INVALID&studentId=99: HTTP 400 -> {"error":"Invalid status filter"}
- POST /api/sessions/2/confirm (hôm nay 2026-12-23, PENDING): HTTP 200 -> session #2 status="CONFIRMED".
- POST /api/sessions/2/confirm (xác nhận lại): HTTP 409 -> {"error":"Only PENDING sessions can be confirmed"}
- POST /api/sessions/1/confirm (đã CONFIRMED): HTTP 409 -> {"error":"Only PENDING sessions can be confirmed"}
- POST /api/sessions/19/confirm (đã qua ngày 2026-12-20): HTTP 409 -> {"error":"Cannot confirm a past session"}
- POST /api/sessions/999/confirm (không tồn tại): HTTP 404 -> {"error":"Session not found"}
- POST /api/sessions/abc/confirm (sai kiểu): HTTP 400 -> {"error":"Invalid value for parameter 'id'"}
- Hồi quy đặt buổi POST /api/sessions: đặt mới hợp lệ (2026-12-31, #23) -> HTTP 201 (price=160000, PENDING);
  trùng gia sư -> HTTP 409; trùng học viên -> HTTP 409; vượt hạn mức tuần HV 1 -> HTTP 409.

[2. Kết quả kiểm thử trình duyệt thật (Playwright + Chrome profile tạm, do agent thực hiện trên http://localhost:5173)]
- Kiểm tra ban đầu: hiển thị "Ngày hệ thống: 2026-12-23", ngày 2026-12-23 đúng thứ tự #1, #3, #2.
- Dùng hai bộ lọc cùng lúc: chọn học viên "Le Bao Anh" (studentId=3) + trạng thái "Chờ xác nhận" (PENDING) -> hiển thị #23, #7, #3, #19.
- Bấm "Xác nhận" trên buổi quá hạn #19 -> hiện banner lỗi "Cannot confirm a past session".
- Bấm "Xác nhận" trên buổi PENDING hợp lệ #3 (2026-12-23) -> hiện banner "Đã xác nhận buổi #3"; #3 biến mất khỏi danh sách PENDING (còn #23, #7, #19).
- Chuyển lọc sang "Đã xác nhận" (CONFIRMED) -> #3 xuất hiện với trạng thái "Đã xác nhận" và không còn nút "Xác nhận".
- Tải lại trang (reload): buổi #3 vẫn giữ nguyên trạng thái "Đã xác nhận" (không còn nút "Xác nhận"), ngày 2026-12-23 vẫn đúng thứ tự #1, #3, #2; 0 lỗi JavaScript/React (Page errors: []).

[3. Kiểm thử tự động & build]
- ./gradlew test: 18/18 PASS (SessionServiceTest: 14, SessionControllerTest: 4).
- frontend npm run build: thành công (built in 555ms).
```

---

## 3. Bằng chứng chạy thật – mục 4.2 (Thêm giờ và lịch sử)

Ghi các ca: giờ thêm trước 18:00, giờ thêm vắt qua mốc 18:00, buổi dài hơn 3 giờ sau khi thêm, kết thúc đúng 21:00, kết thúc sau 21:00, vượt hạn mức giờ/tuần, thêm giờ lần 3, số giờ thêm sai, buổi đã qua, xem lịch sử.

```shell
# Kiểm thử API thật (curl) trên MySQL 8 (bảng session_extensions tự tạo bởi ddl-auto=update)
curl -s -i -X POST http://localhost:8080/api/sessions/8/extend -H "Content-Type: application/json" -d '{"extraHours":2}'
curl -s -i -X POST http://localhost:8080/api/sessions/4/extend -H "Content-Type: application/json" -d '{"extraHours":1}'
curl -s -i -X POST http://localhost:8080/api/sessions/6/extend -H "Content-Type: application/json" -d '{"extraHours":1}'
curl -s -i -X POST http://localhost:8080/api/sessions/20/extend -H "Content-Type: application/json" -d '{"extraHours":1}'
curl -s -i -X POST http://localhost:8080/api/sessions/5/extend -H "Content-Type: application/json" -d '{"extraHours":1}'
curl -s -i -X POST http://localhost:8080/api/sessions/7/extend -H "Content-Type: application/json" -d '{"extraHours":1}'
curl -s -i -X POST http://localhost:8080/api/sessions/19/extend -H "Content-Type: application/json" -d '{"extraHours":1}'
curl -s -i -X POST http://localhost:8080/api/sessions/11/extend -H "Content-Type: application/json" -d '{"extraHours":1}'
curl -s -i -X POST http://localhost:8080/api/sessions/9/extend -H "Content-Type: application/json" -d '{"extraHours":1}'
curl -s -i -X POST http://localhost:8080/api/sessions/999/extend -H "Content-Type: application/json" -d '{"extraHours":1}'
curl -s -i -X POST http://localhost:8080/api/sessions/8/extend -H "Content-Type: application/json" -d '{"extraHours":3}'
curl -s -i -X POST http://localhost:8080/api/sessions/8/extend -H "Content-Type: application/json" -d '{"extraHours":0}'
curl -s -i -X POST http://localhost:8080/api/sessions/abc/extend -H "Content-Type: application/json" -d '{"extraHours":1}'
curl -s -i http://localhost:8080/api/sessions/8/extensions
```

```text
[1. Truy vấn MySQL]
- SHOW TABLES: có đủ session_extensions, sessions, students, tutors.
- DESCRIBE session_extensions: id (PK), session_id (FK -> sessions), old_end_time, new_end_time, extra_hours, fee (bigint), created_date.

[2. Kết quả API curl]
- #8 thêm 2 giờ (vắt qua 18:00: 17:00-18:00 100% = 180.000, 18:00-19:00 150% = 270.000; buổi thành 4 giờ > 3 giờ):
  HTTP 200 -> fee=450000, price=360000 (giữ nguyên), extensionFee=450000, hours=4, endTime="19:00", extensionCount=1, history có 1 dòng (17:00 -> 19:00).
- #4 thêm 1 giờ (trước 18:00: 16:00-17:00, 100%): HTTP 200 -> fee=160000, hours=3, endTime="17:00", extensionCount=1.
- #6 thêm 1 giờ (từ 18:00 trở đi: 20:00-21:00, 150%; kết thúc đúng 21:00; HV 2 chạm đúng hạn mức 8/8 giờ tuần):
  HTTP 200 -> fee=330000, hours=2, endTime="21:00", extensionCount=1.
- #20 thêm 1 giờ (kết thúc quá 21:00): HTTP 409 -> {"error":"Extended session cannot end after 21:00"}
- #5 thêm 1 giờ (HV 1 vượt hạn mức 6 giờ/tuần): HTTP 409 -> {"error":"Student weekly hour limit exceeded"}
- #7 thêm 1 giờ (đã thêm 2 lần): HTTP 409 -> {"error":"Session has reached the maximum of 2 extensions"}
- #19 thêm 1 giờ (buổi đã qua 2026-12-20): HTTP 409 -> {"error":"Cannot extend a past session"}
- #11 (COMPLETED) và #9 (CANCELLED): HTTP 409 -> {"error":"Only PENDING or CONFIRMED sessions can be extended"}
- #999 (không tồn tại): HTTP 404 -> {"error":"Session not found"}
- extraHours=3 hoặc 0: HTTP 400 -> {"error":"extraHours must be 1 or 2"}; id=abc: HTTP 400 -> {"error":"Invalid value for parameter 'id'"}
- Xác minh không thay đổi sau yêu cầu bị từ chối: #5 (hours=2, extCount=0, extFee=0, extensions=[]) và #20 (hours=1, extCount=0, extFee=0, extensions=[]) giữ nguyên hoàn toàn.
- GET /api/sessions/8/extensions: HTTP 200 -> [{"id":1,"sessionId":8,"oldEndTime":"17:00","newEndTime":"19:00","extraHours":2,"fee":450000,"createdDate":"2026-12-23"}].

[3. Kết quả kiểm thử trình duyệt thật (Playwright + Chrome profile tạm, do agent thực hiện trên http://localhost:5173)]
- Bấm "Lịch sử" ở #8 -> hiển thị 17:00 -> 19:00, +2 giờ, 450.000 VND, 2026-12-23.
- Bấm "Thêm giờ" ở #18 (09:00-11:00, 2 giờ), chọn 2 giờ và lưu -> banner "Đã thêm 2 giờ cho buổi #18 (phí 300.000 VND)", dòng #18 cập nhật "09:00 – 13:00 (4 giờ)" và "600.000 VND".
- Bấm "Thêm giờ" ở #20 (+1 giờ) -> hiện banner lỗi "Extended session cannot end after 21:00".
- Tải lại trang (reload): #18 vẫn hiển thị "09:00 – 13:00 (4 giờ)", "600.000 VND", bấm "Lịch sử" tải lại từ server hiển thị đúng dòng 11:00 -> 13:00, +2 giờ, 300.000 VND; 0 lỗi JS/React (Page errors: []).

[4. Kiểm thử tự động & build]
- ./gradlew test: 32/32 PASS (SessionServiceTest: 25, SessionControllerTest: 7).
- frontend npm run build: thành công (built in 646ms).
```

---

## 4. Bằng chứng chạy thật – mục 4.3 (Hoàn thành buổi, điểm thưởng và báo cáo)

Ghi các ca: hoàn thành không dùng điểm, dùng điểm, dùng đúng mức tối đa, dùng quá 30%, dùng quá số điểm đang có, số điểm sai, buổi chưa tới ngày, buổi rút ngắn do gia sư (theo quyết định của bạn), báo cáo một khoảng ngày, báo cáo sai tham số.

```shell
# Hoàn thành buổi & điểm thưởng & actualHours (curl)
curl -s -i -X POST http://localhost:8080/api/sessions/10/complete -H "Content-Type: application/json" -d '{"pointsToUse":41}'
curl -s -i -X POST http://localhost:8080/api/sessions/1/complete -H "Content-Type: application/json" -d '{"pointsToUse":61,"actualHours":1}'
curl -s -i -X POST http://localhost:8080/api/sessions/1/complete -H "Content-Type: application/json" -d '{"pointsToUse":-1}'
curl -s -i -X POST http://localhost:8080/api/sessions/1/complete -H "Content-Type: application/json" -d '{"pointsToUse":"abc"}'
curl -s -i -X POST http://localhost:8080/api/sessions/1/complete -H "Content-Type: application/json" -d '{"pointsToUse":1.5}'
curl -s -i -X POST http://localhost:8080/api/sessions/1/complete -H "Content-Type: application/json" -d '{"actualHours":0}'
curl -s -i -X POST http://localhost:8080/api/sessions/1/complete -H "Content-Type: application/json" -d '{"actualHours":3}'
curl -s -i -X POST http://localhost:8080/api/sessions/5/complete -H "Content-Type: application/json" -d '{"pointsToUse":0}'
curl -s -i -X POST http://localhost:8080/api/sessions/19/complete -H "Content-Type: application/json" -d '{"pointsToUse":0}'
curl -s -i -X POST http://localhost:8080/api/sessions/999/complete -H "Content-Type: application/json" -d '{"pointsToUse":0}'
curl -s -i -X POST http://localhost:8080/api/sessions/10/complete -H "Content-Type: application/json" -d '{"pointsToUse":40}'
curl -s -i -X POST http://localhost:8080/api/sessions/10/complete -H "Content-Type: application/json" -d '{"pointsToUse":0}'
curl -s -i -X POST http://localhost:8080/api/sessions/1/complete -H "Content-Type: application/json" -d '{"pointsToUse":0,"actualHours":1}'
curl -s -i -X POST http://localhost:8080/api/sessions/3/complete -H "Content-Type: application/json" -d '{}'
# Dùng đúng trần 30% trên buổi #24 hôm nay (HV 4 có 300 điểm, giá 160.000 -> tối đa 48 điểm)
curl -s -i -X POST http://localhost:8080/api/sessions/24/complete -H "Content-Type: application/json" -d '{"pointsUsed":48}'
# Báo cáo tổng hợp
curl -s -i "http://localhost:8080/api/reports/summary?from=2026-12-01&to=2026-12-31"
curl -s -i "http://localhost:8080/api/reports/summary?from=2026-12-28&to=2026-12-31"
curl -s -i "http://localhost:8080/api/reports/summary?from=2026-12-18&to=2026-12-25"
curl -s -i "http://localhost:8080/api/reports/summary?from=2026-12-31&to=2026-12-01"
curl -s -i "http://localhost:8080/api/reports/summary?from=2026-02-30&to=2026-12-31"
curl -s -i "http://localhost:8080/api/reports/summary?from=2026-12-01"
```

```text
[1. Truy vấn MySQL]
- DESCRIBE sessions: có cột actual_hours (int, Null=YES, Default=NULL) tự tạo bởi ddl-auto=update.

[2. Kết quả API curl]
- Hoàn thành dùng điểm (#10, không nhập actualHours, dùng 40 điểm): HTTP 200 -> totalAmount=500000, maxPoints=150, paidAmount=460000, pointsEarned=46, studentPoints=46, completedDate="2026-12-23", actualHours=2.
- Hoàn thành lặp lại #10: HTTP 409 -> {"error":"Only CONFIRMED sessions can be completed"}; GET /api/students xác nhận HV 2 vẫn giữ 46 điểm (không cộng 2 lần). Sau COMPLETED, confirm/extend #10 đều trả HTTP 409.
- Hoàn thành không dùng điểm (#3, body rỗng {}): HTTP 200 -> paidAmount=250000, pointsEarned=25, studentPoints=25, actualHours=1.
- Hoàn thành rút ngắn do gia sư (#1, actualHours=1, pointsToUse=0 theo mục 5 docs/SPEC.md): HTTP 200 -> totalAmount=200000, maxPoints=60, paidAmount=200000, pointsEarned=20, studentPoints=140, actualHours=1.
- Hoàn thành dùng đúng mức tối đa 30% (#24, price=160000, pointsUsed=48): HTTP 200 -> maxPoints=48, paidAmount=112000, pointsEarned=11, studentPoints=263.
- Dùng quá 30% (#1 actualHours=1, pointsToUse=61 > 60): HTTP 409 -> {"error":"pointsToUse exceeds the 30% limit"}
- Dùng quá số điểm đang có (#10 pointsToUse=41 > 40): HTTP 409 -> {"error":"Student does not have enough points"}
- Số điểm sai: pointsToUse=-1 -> HTTP 400; pointsToUse="abc" -> HTTP 400; pointsToUse=1.5 -> HTTP 400; actualHours=0 hoặc 3 -> HTTP 400.
- Buổi chưa tới ngày (#5, 2026-12-26 > TODAY): HTTP 409 -> {"error":"Cannot complete a future session"}
- Sai trạng thái (#19 PENDING): HTTP 409 -> {"error":"Only CONFIRMED sessions can be completed"}; #999 -> HTTP 404.
- Báo cáo 2026-12-01..2026-12-31 (dữ liệu gốc trước hoàn thành mới): HTTP 200 -> completedCount=6, cancelledCount=3, totalRevenue=2470000, cancelRate=33.
- Báo cáo 2026-12-28..2026-12-31 (mẫu số bằng 0): HTTP 200 -> completedCount=0, cancelledCount=0, totalRevenue=0, cancelRate=0.
- Báo cáo 2026-12-18..2026-12-25 (sau khi hoàn thành #10, #1, #3 -> 1 huỷ / 7 hoàn thành = 12,5%): HTTP 200 -> completedCount=7, cancelledCount=1, totalRevenue=2620000, cancelRate=13 (làm tròn half-up).
- Báo cáo sai tham số: from > to -> HTTP 400; 2026-02-30 -> HTTP 400; thiếu to -> HTTP 400.

[3. Kết quả kiểm thử trình duyệt thật (Playwright + Chrome profile tạm, do agent thực hiện trên http://localhost:5173)]
- Xem báo cáo 2026-12-18..2026-12-25 -> hiển thị "Hoàn thành 7", "Đã huỷ 1", "Doanh thu 2.620.000 VND", "Tỷ lệ huỷ 13%".
- Hoàn thành buổi #2 qua form Hoàn thành (nhập pointsToUse=46, bỏ trống actualHours) -> banner "Đã hoàn thành buổi #2 · Thực trả 314.000 VND · Tích 31 điểm · Điểm mới: 31"; điểm HV 2 trên thanh điểm tự cập nhật ngay từ "46 điểm" sang "31 điểm" (không cần reload).
- Tải lại trang (reload): #2 vẫn "Đã học xong" (314.000 VND), HV 2 vẫn "31 điểm", xem lại báo cáo 2026-12-18..2026-12-25 cập nhật thành "Hoàn thành 8, Đã huỷ 1, Doanh thu 2.934.000 VND, Tỷ lệ huỷ 11%".
- Nhập khoảng báo cáo sai 2026-12-31..2026-12-01 -> hiện banner lỗi "from must be on or before to"; 0 lỗi JS/React (Page errors: []).

[4. Kiểm thử tự động & build]
- ./gradlew test: 47/47 PASS (SessionServiceTest: 36, SessionControllerTest: 9, ReportControllerTest: 2).
- frontend npm run build: thành công (built in 845ms).
```

---

## 5. Phản biện mã agent – mục 4.4 (`sample-agent.diff`)

| STT | Đoạn mã lỗi | Hậu quả khi chạy thật (ví dụ bằng dữ liệu mẫu) | Cách sửa đúng |
|---|---|---|---|
| 1 | | | |
| 2 | | | |
| 3 | | | |

---

## 6. Git, phạm vi sửa và build (mục 4.5)

Dán kết quả `git log --oneline`, `git diff --stat <commit đầu> HEAD`, `git status` và `npm run build` (trong `frontend/`). Ghi 1–2 câu nhận xét: có tệp nào bị sửa ngoài phạm vi không.

```text
(Dán kết quả tại đây)
```
