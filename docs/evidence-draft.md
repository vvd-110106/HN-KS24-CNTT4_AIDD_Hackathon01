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
