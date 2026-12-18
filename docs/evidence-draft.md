# Bản nháp bằng chứng chạy thật (evidence-draft.md)

## Mục 4.1 – Thứ tự danh sách, lọc theo học viên và xác nhận buổi

Ngày hệ thống (`TUTORHUB_TODAY`): `2026-12-23` (kiểm tra `GET /api/health`).
Dữ liệu mẫu được nạp mới từ `tutorhub-sessions/database/init.sql` (`6` gia sư, `4` học viên, `22` buổi học).

### 1. Kiểm tra `/api/health`
```shell
curl -s -i http://localhost:8080/api/health
```
```text
HTTP/1.1 200 
Content-Type: application/json

{"today":"2026-12-23","ok":true}
```

### 2. Kiểm tra thứ tự danh sách `GET /api/sessions` (trước khi đổi trạng thái)
```shell
curl -s http://localhost:8080/api/sessions
```
```text
Total sessions: 22
#20 | 2026-12-30 | 20:00 | student=4 | PENDING
#18 | 2026-12-29 | 09:00 | student=2 | PENDING
#7  | 2026-12-28 | 10:00 | student=3 | PENDING
#8  | 2026-12-27 | 15:00 | student=4 | CONFIRMED
#5  | 2026-12-26 | 17:00 | student=1 | CONFIRMED
#9  | 2026-12-25 | 08:00 | student=1 | CANCELLED
#21 | 2026-12-24 | 10:00 | student=1 | PENDING
#4  | 2026-12-24 | 14:00 | student=4 | PENDING
#6  | 2026-12-24 | 19:00 | student=2 | CONFIRMED
#1  | 2026-12-23 | 09:00 | student=1 | CONFIRMED
#3  | 2026-12-23 | 09:00 | student=3 | PENDING
#2  | 2026-12-23 | 18:00 | student=2 | PENDING
#10 | 2026-12-22 | 18:00 | student=2 | CONFIRMED
#11 | 2026-12-21 | 16:00 | student=3 | COMPLETED
#22 | 2026-12-21 | 19:00 | student=2 | COMPLETED
#19 | 2026-12-20 | 18:00 | student=3 | PENDING
#12 | 2026-12-19 | 09:00 | student=4 | COMPLETED
#13 | 2026-12-18 | 19:00 | student=2 | COMPLETED
#14 | 2026-12-17 | 17:00 | student=1 | CANCELLED
#15 | 2026-12-16 | 14:00 | student=3 | COMPLETED
#16 | 2026-12-15 | 10:00 | student=4 | CANCELLED
#17 | 2026-12-12 | 15:00 | student=1 | COMPLETED

--- Riêng ngày 2026-12-23 ---
#1 | 2026-12-23 | 09:00-11:00 | CONFIRMED
#3 | 2026-12-23 | 09:00-10:00 | PENDING
#2 | 2026-12-23 | 18:00-20:00 | PENDING
```

### 3. Lọc theo `studentId`, `status` và lọc kết hợp
```shell
curl -s "http://localhost:8080/api/sessions?studentId=3"
```
```text
HTTP/1.1 200
#7  | 2026-12-28 | 10:00 | student=3 | PENDING
#3  | 2026-12-23 | 09:00 | student=3 | PENDING
#11 | 2026-12-21 | 16:00 | student=3 | COMPLETED
#19 | 2026-12-20 | 18:00 | student=3 | PENDING
#15 | 2026-12-16 | 14:00 | student=3 | COMPLETED
```

```shell
curl -s "http://localhost:8080/api/sessions?status=CONFIRMED"
```
```text
HTTP/1.1 200
#8  | 2026-12-27 | 15:00 | student=4 | CONFIRMED
#5  | 2026-12-26 | 17:00 | student=1 | CONFIRMED
#6  | 2026-12-24 | 19:00 | student=2 | CONFIRMED
#1  | 2026-12-23 | 09:00 | student=1 | CONFIRMED
#10 | 2026-12-22 | 18:00 | student=2 | CONFIRMED
```

```shell
curl -s "http://localhost:8080/api/sessions?studentId=1&status=CONFIRMED"
```
```text
HTTP/1.1 200
#5 | 2026-12-26 | 17:00 | student=1 | CONFIRMED
#1 | 2026-12-23 | 09:00 | student=1 | CONFIRMED
```

### 4. Các ca lỗi lọc (`400`, `404`)
```shell
curl -s -i "http://localhost:8080/api/sessions?studentId=abc"
```
```text
HTTP/1.1 400 
Content-Type: application/json

{"error":"studentId must be a positive integer"}
```

```shell
curl -s -i "http://localhost:8080/api/sessions?studentId=0"
```
```text
HTTP/1.1 400 
Content-Type: application/json

{"error":"studentId must be a positive integer"}
```

```shell
curl -s -i "http://localhost:8080/api/sessions?studentId=99"
```
```text
HTTP/1.1 404 
Content-Type: application/json

{"error":"Student not found"}
```

```shell
curl -s -i "http://localhost:8080/api/sessions?status=INVALID&studentId=99"
```
```text
HTTP/1.1 400 
Content-Type: application/json

{"error":"Invalid status filter"}
```

### 5. Xác nhận buổi học `POST /api/sessions/{id}/confirm`
```shell
curl -s -i -X POST http://localhost:8080/api/sessions/2/confirm
```
```text
HTTP/1.1 200 
Content-Type: application/json

{"session":{"id":2,"tutor":{"id":3,"name":"Le Hoang Phuc","subject":"ENGLISH","hourlyRate":180000},"student":{"id":2,"name":"Tran Minh Chau","weeklyHourLimit":8,"points":40},"sessionDate":"2026-12-23","startTime":"18:00","hours":2,"price":360000,"status":"CONFIRMED","extensionCount":0,"extensionFee":0,"pointsUsed":0,"paidAmount":0,"pointsEarned":0,"completedDate":null,"endTime":"20:00"}}
```

```shell
curl -s -i -X POST http://localhost:8080/api/sessions/2/confirm
```
```text
HTTP/1.1 409 
Content-Type: application/json

{"error":"Only PENDING sessions can be confirmed"}
```

```shell
curl -s -i -X POST http://localhost:8080/api/sessions/1/confirm
```
```text
HTTP/1.1 409 
Content-Type: application/json

{"error":"Only PENDING sessions can be confirmed"}
```

```shell
curl -s -i -X POST http://localhost:8080/api/sessions/19/confirm
```
```text
HTTP/1.1 409 
Content-Type: application/json

{"error":"Cannot confirm a past session"}
```

```shell
curl -s -i -X POST http://localhost:8080/api/sessions/999/confirm
```
```text
HTTP/1.1 404 
Content-Type: application/json

{"error":"Session not found"}
```

```shell
curl -s -i -X POST http://localhost:8080/api/sessions/abc/confirm
```
```text
HTTP/1.1 400 
Content-Type: application/json

{"error":"Invalid value for parameter 'id'"}
```

### 6. Kiểm tra hồi quy đặt buổi `POST /api/sessions`
```shell
curl -s -i -X POST http://localhost:8080/api/sessions -H "Content-Type: application/json" -d '{"tutorId":2,"studentId":3,"sessionDate":"2026-12-31","startTime":"10:00","hours":1}'
```
```text
HTTP/1.1 201 
Content-Type: application/json

{"session":{"id":23,"tutor":{"id":2,"name":"Tran Bao Ngoc","subject":"MATH","hourlyRate":160000},"student":{"id":3,"name":"Le Bao Anh","weeklyHourLimit":6,"points":0},"sessionDate":"2026-12-31","startTime":"10:00","hours":1,"price":160000,"status":"PENDING","extensionCount":0,"extensionFee":0,"pointsUsed":0,"paidAmount":0,"pointsEarned":0,"completedDate":null,"endTime":"11:00"}}
```

```shell
curl -s -i -X POST http://localhost:8080/api/sessions -H "Content-Type: application/json" -d '{"tutorId":2,"studentId":4,"sessionDate":"2026-12-31","startTime":"14:00","hours":1}'
```
```text
HTTP/1.1 409 
Content-Type: application/json

{"error":"Tutor already has a session on this date"}
```

```shell
curl -s -i -X POST http://localhost:8080/api/sessions -H "Content-Type: application/json" -d '{"tutorId":4,"studentId":3,"sessionDate":"2026-12-31","startTime":"14:00","hours":1}'
```
```text
HTTP/1.1 409 
Content-Type: application/json

{"error":"Student already has a session on this date"}
```

```shell
curl -s -i -X POST http://localhost:8080/api/sessions -H "Content-Type: application/json" -d '{"tutorId":2,"studentId":1,"sessionDate":"2026-12-27","startTime":"10:00","hours":1}'
```
```text
HTTP/1.1 409 
Content-Type: application/json

{"error":"Student weekly hour limit exceeded"}
```

### 7. Kiểm thử giao diện mục 4.1 trên trình duyệt thật (Playwright + Google Chrome profile tạm, do agent thực hiện)
- Mở `http://localhost:5173`: hiển thị `Ngày hệ thống: 2026-12-23`, thứ tự ngày `2026-12-23` là `#1 (Đã xác nhận)`, `#3 (Chờ xác nhận)`, `#2 (Đã xác nhận)`.
- Chọn bộ lọc học viên `Le Bao Anh` (`studentId=3`): hiển thị `#23, #7, #3, #11, #19, #15`.
- Kết hợp chọn trạng thái `Chờ xác nhận` (`PENDING`): hiển thị `#23, #7, #3, #19`.
- Bấm **Xác nhận** buổi quá khứ `#19` (`2026-12-20`): hiện banner lỗi `Cannot confirm a past session` (HTTP 409).
- Bấm **Xác nhận** buổi hợp lệ `#3` (`2026-12-23`): hiện banner thành công `Đã xác nhận buổi #3`, dòng `#3` biến mất khỏi danh sách lọc `PENDING` (còn `#23, #7, #19`).
- Chuyển lọc trạng thái sang `Đã xác nhận` (`CONFIRMED`, vẫn giữ học viên `Le Bao Anh`): buổi `#3` xuất hiện với trạng thái `Đã xác nhận` và không còn nút `Xác nhận`.
- Tải lại trang (`page.reload`): buổi `#3` vẫn là `Đã xác nhận` (không còn nút `Xác nhận`), thứ tự ngày `2026-12-23` vẫn là `#1, #3, #2`.
- Console / Page errors: `Page errors: []` (0 lỗi JS/React; chỉ có log HTTP 409 chủ ý khi bấm `#19` và 404 `/favicon.ico`).

---

## Mục 4.2 – Thêm giờ học và lịch sử thêm giờ

### 1. Kiểm tra MySQL tự tạo bảng `session_extensions` (`ddl-auto=update`)
```text
SHOW TABLES: session_extensions, sessions, students, tutors
DESCRIBE session_extensions:
  id (bigint, PRI, auto_increment), session_id (bigint, MUL/FK), old_end_time (time(6)),
  new_end_time (time(6)), extra_hours (int), fee (bigint), created_date (date)
```

### 2. Kết quả kiểm thử API thật (`curl`)
- `POST /api/sessions/8/extend {"extraHours":2}` (vắt qua mốc 18:00: 17:00–18:00 = 180.000 + 18:00–19:00 = 270.000; buổi thành 4 giờ > 3 giờ):
  `HTTP 200`, `fee: 450000`, `price: 360000` (giữ nguyên), `extensionFee: 450000`, `hours: 4`, `endTime: "19:00"`, `extensionCount: 1`, `history: [{"id":1,"sessionId":8,"oldEndTime":"17:00","newEndTime":"19:00","extraHours":2,"fee":450000,"createdDate":"2026-12-23"}]`.
- `POST /api/sessions/4/extend {"extraHours":1}` (trước 18:00: 16:00–17:00, 100%):
  `HTTP 200`, `fee: 160000`, `hours: 3`, `endTime: "17:00"`, `extensionCount: 1`.
- `POST /api/sessions/6/extend {"extraHours":1}` (từ 18:00 trở đi: 20:00–21:00, 150%, kết thúc đúng `21:00`, HV 2 đúng hạn mức 8/8 giờ tuần):
  `HTTP 200`, `fee: 330000`, `hours: 2`, `endTime: "21:00"`, `extensionCount: 1`.
- `POST /api/sessions/20/extend {"extraHours":1}` (kết thúc quá `21:00`): `HTTP 409`, `{"error":"Extended session cannot end after 21:00"}`.
- `POST /api/sessions/5/extend {"extraHours":1}` (HV 1 vượt hạn mức tuần 6 giờ): `HTTP 409`, `{"error":"Student weekly hour limit exceeded"}`.
- `POST /api/sessions/7/extend {"extraHours":1}` (đã thêm 2 lần, lần 3 bị chặn): `HTTP 409`, `{"error":"Session has reached the maximum of 2 extensions"}`.
- `POST /api/sessions/19/extend {"extraHours":1}` (buổi đã qua `2026-12-20`): `HTTP 409`, `{"error":"Cannot extend a past session"}`.
- `POST /api/sessions/11/extend {"extraHours":1}` (`COMPLETED`) và `#9` (`CANCELLED`): `HTTP 409`, `{"error":"Only PENDING or CONFIRMED sessions can be extended"}`.
- `POST /api/sessions/999/extend {"extraHours":1}` (không tồn tại): `HTTP 404`, `{"error":"Session not found"}`.
- `POST /api/sessions/8/extend {"extraHours":3}` và `{"extraHours":0}`: `HTTP 400`, `{"error":"extraHours must be 1 or 2"}`; `id=abc`: `HTTP 400`, `{"error":"Invalid value for parameter 'id'"}`.
- Kiểm tra không thay đổi khi bị từ chối: `#5` giữ nguyên `hours=2, extCount=0, extFee=0, extensions=[]`; `#20` giữ nguyên `hours=1, extCount=0, extFee=0, extensions=[]`.
- `GET /api/sessions/8/extensions`: `HTTP 200`, trả danh sách 1 bản ghi lịch sử `17:00 -> 19:00`, `fee: 450000`.

### 3. Kiểm thử giao diện mục 4.2 trên trình duyệt thật (Playwright + Chrome profile tạm, do agent thực hiện)
- Mở `http://localhost:5173`, bấm `Lịch sử` ở `#8`: hiển thị `17:00 -> 19:00`, `+2 giờ`, `450.000 VND`, `2026-12-23`.
- Bấm `Thêm giờ` ở `#18` (`09:00–11:00`), chọn `2 giờ` và lưu: banner `Đã thêm 2 giờ cho buổi #18 (phí 300.000 VND)`, dòng `#18` cập nhật `09:00 – 13:00 (4 giờ)`, `600.000 VND`.
- Bấm `Thêm giờ` ở `#20` (`+1 giờ`): banner lỗi `Extended session cannot end after 21:00`.
- Tải lại trang (`page.reload`): `#18` vẫn hiển thị `09:00 – 13:00 (4 giờ)`, `600.000 VND`, bấm `Lịch sử` hiện đầy đủ dòng `11:00 -> 13:00`, `+2 giờ`, `300.000 VND`, `2026-12-23`; `Page errors: []`.

---

## Mục 4.3 – Hoàn thành buổi, điểm thưởng, `actualHours` và báo cáo

### 1. Kiểm tra MySQL tự tạo cột `actual_hours` (`ddl-auto=update`)
```text
DESCRIBE sessions:
  ... completed_date (date, YES, NULL), actual_hours (int, YES, NULL)
```

### 2. Kết quả kiểm thử API thật (`curl`)
- `POST /api/sessions/10/complete {"pointsToUse":40}` (không nhập `actualHours`, HV 2 có 40 điểm, `price=500000`):
  `HTTP 200`, `totalAmount: 500000`, `maxPoints: 150`, `paidAmount: 460000`, `pointsEarned: 46`, `studentPoints: 46`, `completedDate: "2026-12-23"`, `actualHours: 2`.
- Gọi hoàn thành lặp lại `#10`: `HTTP 409`, `{"error":"Only CONFIRMED sessions can be completed"}`; kiểm tra `GET /api/students` HV 2 giữ nguyên `46` điểm (không cộng điểm hai lần).
- Sau `COMPLETED`, gọi `POST /api/sessions/10/confirm` và `POST /api/sessions/10/extend`: đều `HTTP 409`.
- `POST /api/sessions/1/complete {"pointsToUse":0,"actualHours":1}` (Quy tắc tự quyết: buổi `#1` 2 giờ giá `200.000`/h, rút ngắn còn `1` giờ):
  `HTTP 200`, `totalAmount: 200000`, `maxPoints: 60`, `paidAmount: 200000`, `pointsEarned: 20`, `studentPoints: 140`, `actualHours: 1`, `completedDate: "2026-12-23"`.
- `POST /api/sessions/3/complete {}` (không dùng điểm, body rỗng):
  `HTTP 200`, `paidAmount: 250000`, `pointsEarned: 25`, `studentPoints: 25`, `actualHours: 1`.
- Dùng đúng mức trần 30% (`#24` ngày `2026-12-23`, `160.000`, HV 4 có 300 điểm, gửi `{"pointsUsed":48}`):
  `HTTP 200`, `maxPoints: 48`, `paidAmount: 112000`, `pointsEarned: 11`, `studentPoints: 263`.
- Các ca lỗi hoàn thành:
  - `#10` `pointsToUse: 41` (vượt số điểm đang có 40) → `HTTP 409`, `{"error":"Student does not have enough points"}`.
  - `#1` `actualHours: 1, pointsToUse: 61` (vượt trần 30% = 60 điểm) → `HTTP 409`, `{"error":"pointsToUse exceeds the 30% limit"}`.
  - `#1` `pointsToUse: -1` → `HTTP 400`, `{"error":"pointsToUse must be a non-negative integer"}`; `pointsToUse: "abc"` và `1.5` → `HTTP 400`, `{"error":"Invalid JSON payload"}`.
  - `#1` `actualHours: 0` và `actualHours: 3` (> 2) → `HTTP 400`, `{"error":"actualHours must be between 1 and session hours"}`.
  - `#5` (`2026-12-26 > TODAY`, chưa tới ngày) → `HTTP 409`, `{"error":"Cannot complete a future session"}`.
  - `#19` (`PENDING`) → `HTTP 409`, `{"error":"Only CONFIRMED sessions can be completed"}`.
  - `#999` (không tồn tại) → `HTTP 404`, `{"error":"Session not found"}`.
- Báo cáo tổng hợp `GET /api/reports/summary`:
  - `from=2026-12-01&to=2026-12-31` (trước khi hoàn thành thêm): `HTTP 200`, `completedCount: 6, cancelledCount: 3, totalRevenue: 2470000, cancelRate: 33`.
  - `from=2026-12-28&to=2026-12-31` (mẫu số bằng 0): `HTTP 200`, `completedCount: 0, cancelledCount: 0, totalRevenue: 0, cancelRate: 0`.
  - `from=2026-12-18&to=2026-12-25` (sau khi hoàn thành `#10, #1, #3`: `7` hoàn thành, `1` huỷ = `12,5%` làm tròn half-up): `HTTP 200`, `completedCount: 7, cancelledCount: 1, totalRevenue: 2620000, cancelRate: 13`.
  - `from=2026-12-31&to=2026-12-01` → `HTTP 400`, `{"error":"from must be on or before to"}`.
  - `from=2026-02-30&to=2026-12-31` → `HTTP 400`, `{"error":"from is not a valid calendar date"}`.
  - Thiếu `to` (`from=2026-12-01`) → `HTTP 400`, `{"error":"Missing required parameter 'to'"}`.

### 3. Kiểm thử giao diện mục 4.3 trên trình duyệt thật (Playwright + Chrome profile tạm, do agent thực hiện)
- Xem báo cáo `2026-12-18` → `2026-12-25`: hiển thị `Hoàn thành 7`, `Đã huỷ 1`, `Doanh thu 2.620.000 VND`, `Tỷ lệ huỷ 13%`.
- Trước khi hoàn thành `#2`: thanh điểm học viên hiển thị `Tran Minh Chau: 46 điểm`.
- Bấm `Hoàn thành` ở `#2`, nhập `pointsToUse = 46`, bỏ trống `actualHours`, bấm `Xác nhận hoàn thành`:
  - Banner: `Đã hoàn thành buổi #2 · Thực trả 314.000 VND · Tích 31 điểm · Điểm mới: 31`.
  - Thanh điểm học viên cập nhật ngay thành `Tran Minh Chau: 31 điểm` (không cần F5).
  - Dòng `#2` cập nhật `314.000 VND`, `Đã học xong`.
- Tải lại trang (`page.reload`): `Tran Minh Chau` vẫn là `31 điểm`, `#2` vẫn là `Đã học xong`, xem lại báo cáo `2026-12-18..2026-12-25` cập nhật thành `Hoàn thành 8, Đã huỷ 1, Doanh thu 2.934.000 VND, Tỷ lệ huỷ 11%`.
- Nhập khoảng báo cáo ngược `2026-12-31..2026-12-01`: hiện banner lỗi `from must be on or before to`.
- `Page errors: []` (0 lỗi JS/React).

---

## Mục 4.4 & 4.5 – Phản biện `sample-agent.diff`, kiểm thử hồi quy và xác minh CSDL riêng

1. **Phản biện `sample-agent.diff` (đã điền đầy đủ bảng 3 lỗi trong mục 5 của `submission.md`):**
   - Lỗi 1: `calculateExtraHoursFee` chia nguyên `ratePercentFor(hourStart) / 100` (`150 / 100 = 1`), làm buổi `#8` tính sai `360.000` thay vì `450.000` VND.
   - Lỗi 2: `confirmSession` thiếu kiểm tra `status == PENDING`, làm buổi `#9` (`CANCELLED`) bị chuyển ngược sang `CONFIRMED` và làm vượt hạn mức tuần của HV 1.
   - Lỗi 3: `extendSession` dùng `!newEndTime.isBefore(CLOSING_TIME)` cùng `LocalTime.plusHours`, chặn nhầm buổi `#6` kết thúc đúng `21:00` và có nguy cơ quấn vòng qua `00:00`.
2. **Kiểm thử hồi quy giao diện (Playwright + Chrome profile tạm, do agent thực hiện):**
   - Đặt buổi mới `#25` qua form `Đặt buổi học` (`2026-12-30`, `10:00–11:00`, `150.000 VND`), lọc `PENDING`/`COMPLETED`/`CANCELLED`, tải lại trang xác nhận `#25` đã lưu; form Hoàn thành hiển thị gợi ý trần 30% động (`90 -> 45 điểm` khi nhập `actualHours=1`), báo cáo lỗi tự xoá số liệu cũ; `Page errors: []`.
3. **Xác minh schema từ `init.sql` gốc trên CSDL kiểm thử riêng `tutorhub_verify_db` (cổng `8081`):**
   - Trước khởi động backend: 3 bảng (`sessions, students, tutors`).
   - Sau khởi động backend: tự tạo `session_extensions` (có FK `session_id`) và cột `sessions.actual_hours` (`int, YES`); `/api/health` trả `today=2026-12-23`, `/api/sessions` trả `22` buổi, ngày `2026-12-23` là `#1, #3, #2`. Đã dừng cổng `8081` và xoá sạch `tutorhub_verify_db`.
4. **Kiểm thử tự động & build cuối:** `.\gradlew.bat test --rerun-tasks` đạt `48/48 PASS`; `npm run build` trong `frontend/` thành công (`built in 647ms`).
5. **Code Review (tác nhân `Whole-Branch Code Reviewer`):** `No Critical or Important issues found`; đã hoàn thiện các góp ý nhỏ ở commit `97346f9`.
