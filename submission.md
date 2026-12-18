# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 08
- **Họ và tên:**Vũ Văn Đoàn
- **Lớp:**CNTT04
- **Link repository GitHub:**https://github.com/vvd-110106/HN-KS24-CNTT4_AIDD_Hackathon01
- **Hệ điều hành:** (Windows)
- **Phiên bản Java, Node.js:** OpenJDK 17.0.18, Node.js v22.18.0 (npm 11.15.0)

---

## 1. Tài liệu chuẩn bị trước khi giao việc cho agent (mục 4.5)

Ghi đường dẫn các tệp quy ước dự án, đặc tả và kế hoạch trong repository (giảng viên chấm trực tiếp trên các tệp này). Ghi rõ tệp và mục chứa quyết định của bạn về trường hợp buổi học bị rút ngắn do gia sư (mục 4.3):

```text
- Quy ước dự án: AGENTS.md
- Đặc tả kỹ thuật: docs/SPEC.md
- Kế hoạch triển khai: docs/PLAN.md
- Bản nháp bằng chứng chi tiết: docs/evidence-draft.md
- Quyết định về buổi học bị rút ngắn do gia sư (mục 4.3): docs/SPEC.md – Mục 5 ("Quy tắc tự quyết – Buổi học bị rút ngắn do gia sư", gồm 5.1 Câu hỏi, 5.2 Quyết định, 5.3 Lưu trữ/API/Giao diện với cột nullable actual_hours, 5.4 Lý do, 5.5 Ca kiểm).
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
- Mở form Hoàn thành trên #5 (2 giờ, 300.000 VND): hiển thị gợi ý "Tối đa 30%: 90 điểm"; khi nhập actualHours=1 tự cập nhật thành "Tổng dự kiến: 150.000 VND · Tối đa 30%: 45 điểm".
- Nhập khoảng báo cáo sai 2026-12-31..2026-12-01 -> xoá kết quả báo cáo cũ và hiện banner lỗi "from must be on or before to".
- Hồi quy giao diện: đặt buổi mới #25 qua form "Đặt buổi học" (2026-12-30, 10:00-11:00, 150.000 VND), thử các bộ lọc PENDING/COMPLETED/CANCELLED, tải lại trang xác nhận #25 vẫn tồn tại; 0 lỗi JS/React (Page errors: []).

[4. Kiểm thử tự động & build cuối]
- ./gradlew test --rerun-tasks: 48/48 PASS (SessionServiceTest: 37, SessionControllerTest: 9, ReportControllerTest: 2).
- frontend npm run build: thành công (built in 647ms).
```

---

## 5. Phản biện mã agent – mục 4.4 (`sample-agent.diff`)

| STT | Đoạn mã lỗi | Hậu quả khi chạy thật (ví dụ bằng dữ liệu mẫu) | Cách sửa đúng |
|---|---|---|---|
| 1 | `SessionService.java` (`calculateExtraHoursFee`, dòng 220–227 `sample-agent.diff`): `fee += hourlyRate * (ratePercentFor(hourStart) / 100);` | Phép chia số nguyên `150 / 100` trong Java bị cắt phần lẻ thành `1`, nên mọi giờ thêm từ `18:00` trở đi chỉ tính `100%` thay vì `150%`. Ví dụ buổi `#8` (gia sư `#3` giá `180.000` VND/giờ, `15:00–17:00`) thêm `2` giờ (`17:00–18:00` mức `100%` + `18:00–19:00` mức `150%`): đúng phải ra `180.000 + 270.000 = 450.000` VND, nhưng đoạn mã lỗi chỉ tính `180.000 × 1 + 180.000 × 1 = 360.000` VND (thiếu `90.000` VND). | Dùng `long` và nhân trước khi chia: `fee += ((long) hourlyRate * ratePercentFor(hourStart)) / 100L;`. |
| 2 | `SessionService.java` (`confirmSession`, dòng 288–295 `sample-agent.diff`): chỉ kiểm tra `session.getSessionDate().isBefore(getToday())` rồi đặt thẳng `session.setStatus(SessionStatus.CONFIRMED)`, không kiểm tra trạng thái hiện tại là `PENDING`. | Có thể xác nhận nhầm buổi không phải `PENDING`. Ví dụ buổi `#9` (`2026-12-25 >= 2026-12-23`, trạng thái `CANCELLED`, học viên `#1`) khi gọi `POST /api/sessions/9/confirm` bị chuyển ngược từ `CANCELLED` thành `CONFIRMED` thay vì trả `409`, làm "hồi sinh" buổi đã huỷ và đẩy tổng giờ tuần của học viên `#1` từ `6` lên `8` giờ (vượt hạn mức `6` giờ). Tương tự, gọi xác nhận buổi `#1` (đã `CONFIRMED`) cũng trả `200` thay vì `409`. | Bổ sung kiểm tra trạng thái ngay sau `findSession`: `if (session.getStatus() != SessionStatus.PENDING) throw new ApiException(HttpStatus.CONFLICT, "Only PENDING sessions can be confirmed");`. |
| 3 | `SessionService.java` (`extendSession`, dòng 313–317 `sample-agent.diff`): `LocalTime newEndTime = oldEndTime.plusHours(extraHours); if (!newEndTime.isBefore(CLOSING_TIME)) { throw ... }` | Điều kiện `!newEndTime.isBefore(CLOSING_TIME)` tương đương `newEndTime >= 21:00`, nên chặn nhầm buổi kết thúc **đúng `21:00`** (vốn hợp lệ theo đề). Ví dụ buổi `#6` (`2026-12-24`, `19:00–20:00`, `CONFIRMED`, HV `#2` đang có `7/8` giờ tuần `12-21..12-27`) khi thêm `1` giờ kết thúc đúng `21:00` lại bị từ chối nhầm với lỗi `409 "The session must end by 21:00"`. Ngoài ra dùng `LocalTime.plusHours` có rủi ro quấn vòng qua `00:00` khi vượt `23:59`. | Kiểm tra bằng phép cộng số nguyên theo giờ: `int newEndHour = session.getStartTime().getHour() + session.getHours() + extraHours; if (newEndHour > CLOSING_TIME.getHour()) throw new ApiException(HttpStatus.CONFLICT, "Extended session cannot end after 21:00");`. |

---

## 6. Git, phạm vi sửa và build (mục 4.5)

Dán kết quả `git log --oneline`, `git diff --stat <commit đầu> HEAD`, `git status` và `npm run build` (trong `frontend/`). Ghi 1–2 câu nhận xét: có tệp nào bị sửa ngoài phạm vi không.

```text
=== git log --oneline (truoc commit tai lieu cuoi) ===
97346f9 fix: bo sung transactional readOnly, goi y tran 30% va test bien
2d74ae1 feat: hoan thanh buoi, diem thuong, actualHours va bao cao
f66ff35 feat: them gio hoc, tinh phi va lich su
9c4f6fa feat: sua thu tu, loc hoc vien, xac nhan buoi
f259490 docs: them quy uoc, dac ta va ke hoach
fbe7763 chore: them starter-kit goc chua sua

=== git diff --stat fbe7763 HEAD (so voi commit starter-kit goc) ===
 AGENTS.md                                          | 119 +++
 docs/PLAN.md                                       | 405 ++++++++++
 docs/SPEC.md                                       | 464 ++++++++++++
 docs/evidence-draft.md                             | 322 ++++++++
 submission.md                                      | 161 +++-
 .../com/tutorhub/controller/ReportController.java  |  25 +
 .../com/tutorhub/controller/SessionController.java |  34 +-
 .../com/tutorhub/dto/CompleteSessionRequest.java   |  19 +
 .../com/tutorhub/dto/CompleteSessionResponse.java  |  23 +
 .../com/tutorhub/dto/ExtendSessionRequest.java     |  11 +
 .../com/tutorhub/dto/ExtendSessionResponse.java    |  21 +
 .../com/tutorhub/dto/ReportSummaryResponse.java    |  32 +
 .../com/tutorhub/dto/SessionExtensionResponse.java |  57 ++
 .../com/tutorhub/dto/StrictIntegerDeserializer.java|  22 +
 .../com/tutorhub/exception/GlobalExceptionHandler.java | 14 +
 .../java/com/tutorhub/model/SessionExtension.java  |  56 ++
 .../java/com/tutorhub/model/TutoringSession.java   |   6 +
 .../repository/SessionExtensionRepository.java     |   9 +
 .../repository/TutoringSessionRepository.java      |   4 +-
 .../java/com/tutorhub/service/SessionService.java  | 245 +++++-
 .../tutorhub/controller/ReportControllerTest.java  |  46 ++
 .../tutorhub/controller/SessionControllerTest.java | 170 +++++
 .../com/tutorhub/service/SessionServiceTest.java   | 849 +++++++++++++++++++++
 tutorhub-sessions/frontend/src/App.jsx             | 295 ++++++-
 tutorhub-sessions/frontend/src/api/sessionsApi.js  |  42 +-
 tutorhub-sessions/frontend/src/styles.css          |  11 +
 26 files changed, 3443 insertions(+), 19 deletions(-)

=== Xác minh khởi động sạch từ init.sql gốc trên CSDL kiểm thử riêng (tutorhub_verify_db, cổng 8081) ===
- Trước khi bật backend: SHOW TABLES -> sessions, students, tutors.
- Sau khi bật backend: /api/health -> ok=True, today=2026-12-23; /api/sessions -> total=22, 2026-12-23=[#1, #3, #2].
- SHOW TABLES -> session_extensions, sessions, students, tutors; DESCRIBE session_extensions đủ 7 cột (có FK session_id);
  SHOW COLUMNS FROM sessions LIKE 'actual_hours' -> actual_hours | int | YES | NULL.
- Đã dừng cổng 8081 và xoá sạch tutorhub_verify_db.

=== Kiểm thử tự động & Build ===
- .\gradlew.bat test --rerun-tasks: BUILD SUCCESSFUL (48/48 PASS: SessionServiceTest=37, SessionControllerTest=9, ReportControllerTest=2).
- frontend npm run build:
  vite v5.4.21 building for production...
  ✓ 32 modules transformed.
  dist/index.html                   0.42 kB │ gzip:  0.29 kB
  dist/assets/index-CytAX1du.css    1.75 kB │ gzip:  0.68 kB
  dist/assets/index-CZ7uy23I.js   154.04 kB │ gzip: 49.20 kB
  ✓ built in 647ms

=== Kiểm tra git status & quy ước AGENTS.md ===
- git check-ignore -v -- tutorhub-sessions/.env -> tutorhub-sessions/.gitignore:1:.env
- git ls-files | grep -E "\.env$|build/|\.gradle/|node_modules/" -> trống.
- LocalDate.now trong backend/src/main -> trống; double/float trong service -> trống; @Transactional gắn trên extendSession, completeSession, listSessionExtensions(readOnly=true).

=== Nhận xét phạm vi sửa ===
Không có tệp nào bị sửa ngoài phạm vi: toàn bộ thay đổi chỉ nằm trong AGENTS.md, docs/, submission.md, tutorhub-sessions/backend/src/ và tutorhub-sessions/frontend/src/. Các tệp gốc sample-agent.diff, tutorhub-sessions/database/init.sql, CorsConfig.java, .env.example, application.properties và .env đều được giữ nguyên vẹn, không commit tệp rác hay bí mật.
```
