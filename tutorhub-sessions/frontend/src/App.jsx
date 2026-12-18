import { useEffect, useState } from "react";
import {
  completeSession,
  confirmSession,
  createSession,
  extendSession,
  fetchHealth,
  fetchReportSummary,
  fetchSessionExtensions,
  fetchSessions,
  fetchStudents,
  fetchTutors,
} from "./api/sessionsApi";

const INITIAL_FORM = {
  tutorId: "1",
  studentId: "1",
  sessionDate: "2026-12-29",
  startTime: "10:00",
  hours: "1",
};

const STATUS_LABELS = {
  PENDING: "Chờ xác nhận",
  CONFIRMED: "Đã xác nhận",
  COMPLETED: "Đã học xong",
  CANCELLED: "Đã huỷ",
};

const money = (value) => `${Number(value || 0).toLocaleString("vi-VN")} VND`;

export default function App() {
  const [today, setToday] = useState("...");
  const [tutors, setTutors] = useState([]);
  const [students, setStudents] = useState([]);
  const [sessions, setSessions] = useState([]);
  const [form, setForm] = useState(INITIAL_FORM);
  const [filters, setFilters] = useState({ status: "", studentId: "" });
  const [banner, setBanner] = useState(null);
  const [extendingSession, setExtendingSession] = useState(null);
  const [extraHours, setExtraHours] = useState("1");
  const [historyPanel, setHistoryPanel] = useState(null);
  const [completingSession, setCompletingSession] = useState(null);
  const [completeForm, setCompleteForm] = useState({ pointsToUse: "0", actualHours: "" });
  const [reportRange, setReportRange] = useState({ from: "2026-12-01", to: "2026-12-31" });
  const [reportData, setReportData] = useState(null);

  async function refreshList(nextFilters = filters) {
    try {
      const [healthData, sessionsData] = await Promise.all([fetchHealth(), fetchSessions(nextFilters)]);
      setToday(healthData.today);
      setSessions(sessionsData.sessions);
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function refreshStudents() {
    const studentsData = await fetchStudents();
    setStudents(studentsData.students);
  }

  useEffect(() => {
    refreshList();
    Promise.all([fetchTutors(), fetchStudents()])
      .then(([tutorsData, studentsData]) => {
        setTutors(tutorsData.tutors);
        setStudents(studentsData.students);
      })
      .catch((err) => setBanner({ type: "err", text: err.message }));
  }, []);

  async function handleCreate(event) {
    event.preventDefault();
    try {
      const data = await createSession({
        ...form,
        tutorId: Number(form.tutorId),
        studentId: Number(form.studentId),
        hours: Number(form.hours),
      });
      setBanner({ type: "ok", text: `Đã đặt buổi #${data.session.id}` });
      setForm(INITIAL_FORM);
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  function changeFilter(field, value) {
    const next = { ...filters, [field]: value };
    setFilters(next);
    refreshList(next);
  }

  async function handleConfirm(sessionId) {
    try {
      await confirmSession(sessionId);
      setBanner({ type: "ok", text: `Đã xác nhận buổi #${sessionId}` });
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  function openExtendForm(session) {
    setCompletingSession(null);
    setExtendingSession(session);
    setExtraHours("1");
  }

  async function handleExtendSubmit(event) {
    event.preventDefault();
    if (!extendingSession) return;
    try {
      const data = await extendSession(extendingSession.id, Number(extraHours));
      setBanner({
        type: "ok",
        text: `Đã thêm ${extraHours} giờ cho buổi #${extendingSession.id} (phí ${money(data.fee)})`,
      });
      setHistoryPanel({ sessionId: extendingSession.id, extensions: data.history || [] });
      setExtendingSession(null);
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleViewHistory(sessionId) {
    try {
      const data = await fetchSessionExtensions(sessionId);
      setHistoryPanel({ sessionId: data.sessionId, extensions: data.extensions || [] });
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  function openCompleteForm(session) {
    setExtendingSession(null);
    setCompletingSession(session);
    setCompleteForm({ pointsToUse: "0", actualHours: "" });
  }

  async function handleCompleteSubmit(event) {
    event.preventDefault();
    if (!completingSession) return;
    try {
      const payload = {
        pointsToUse: completeForm.pointsToUse === "" ? 0 : Number(completeForm.pointsToUse),
      };
      if (completeForm.actualHours.trim() !== "") {
        payload.actualHours = Number(completeForm.actualHours);
      }
      const data = await completeSession(completingSession.id, payload);
      setBanner({
        type: "ok",
        text: `Đã hoàn thành buổi #${completingSession.id} · Thực trả ${money(data.session.paidAmount)} · Tích ${data.session.pointsEarned} điểm · Điểm mới: ${data.studentPoints}`,
      });
      setCompletingSession(null);
      await Promise.all([refreshList(), refreshStudents()]);
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleFetchReport(event) {
    event.preventDefault();
    try {
      const data = await fetchReportSummary(reportRange.from, reportRange.to);
      setReportData(data);
      setBanner(null);
    } catch (err) {
      setReportData(null);
      setBanner({ type: "err", text: err.message });
    }
  }

  return (
    <div>
      <h1>TutorHub</h1>
      <div className="meta">Quản lý buổi học gia sư · Ngày hệ thống: {today}</div>

      {banner && <div className={`banner ${banner.type}`}>{banner.text}</div>}

      <div className="card">
        <h3>Đặt buổi học</h3>
        <form className="form-grid" onSubmit={handleCreate}>
          <select value={form.tutorId} onChange={(e) => setForm({ ...form, tutorId: e.target.value })}>
            {tutors.map((tutor) => (
              <option key={tutor.id} value={tutor.id}>
                {tutor.name} - {tutor.subject} ({money(tutor.hourlyRate)}/giờ)
              </option>
            ))}
          </select>
          <select value={form.studentId} onChange={(e) => setForm({ ...form, studentId: e.target.value })}>
            {students.map((student) => (
              <option key={student.id} value={student.id}>{student.name}</option>
            ))}
          </select>
          <span />
          <label>
            Ngày học <input type="date" value={form.sessionDate} onChange={(e) => setForm({ ...form, sessionDate: e.target.value })} />
          </label>
          <label>
            Giờ bắt đầu <input value={form.startTime} onChange={(e) => setForm({ ...form, startTime: e.target.value })} />
          </label>
          <label>
            Số giờ{" "}
            <select value={form.hours} onChange={(e) => setForm({ ...form, hours: e.target.value })}>
              <option value="1">1</option>
              <option value="2">2</option>
              <option value="3">3</option>
            </select>
          </label>
          <button type="submit">Đặt buổi</button>
        </form>
      </div>

      <div className="card">
        <div className="filter-row">
          <select value={filters.status} onChange={(e) => changeFilter("status", e.target.value)}>
            <option value="">Tất cả trạng thái</option>
            {Object.entries(STATUS_LABELS).map(([value, label]) => (
              <option key={value} value={value}>{label}</option>
            ))}
          </select>
          <select value={filters.studentId} onChange={(e) => changeFilter("studentId", e.target.value)}>
            <option value="">Tất cả học viên</option>
            {students.map((student) => (
              <option key={student.id} value={student.id}>
                {student.name} ({student.points} điểm)
              </option>
            ))}
          </select>
        </div>
        <div className="student-points-bar" data-testid="student-points-bar">
          {students.map((student) => (
            <span key={student.id} className="pill" data-student-id={student.id}>
              {student.name}: <strong>{student.points} điểm</strong>
            </span>
          ))}
        </div>
        <table>
          <thead>
            <tr>
              <th>ID</th><th>Gia sư</th><th>Học viên</th><th>Ngày học</th><th>Giờ</th><th>Tiền</th><th>Trạng thái</th><th>Thao tác</th>
            </tr>
          </thead>
          <tbody>
            {sessions.map((session) => (
              <tr key={session.id}>
                <td>{session.id}</td>
                <td>{session.tutor?.name}</td>
                <td>{session.student?.name}</td>
                <td>{session.sessionDate}</td>
                <td>{session.startTime} – {session.endTime} ({session.hours} giờ)</td>
                <td>{money(session.status === "COMPLETED" ? session.paidAmount : session.price + session.extensionFee)}</td>
                <td>{STATUS_LABELS[session.status] || session.status}</td>
                <td>
                  <div className="actions">
                    {session.status === "PENDING" && (
                      <button type="button" onClick={() => handleConfirm(session.id)}>
                        Xác nhận
                      </button>
                    )}
                    {(session.status === "PENDING" || session.status === "CONFIRMED") && (
                      <button type="button" className="secondary" onClick={() => openExtendForm(session)}>
                        Thêm giờ
                      </button>
                    )}
                    {session.status === "CONFIRMED" && (
                      <button type="button" onClick={() => openCompleteForm(session)}>
                        Hoàn thành
                      </button>
                    )}
                    <button type="button" className="secondary" onClick={() => handleViewHistory(session.id)}>
                      Lịch sử
                    </button>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {extendingSession && (
        <div className="card" data-testid="extend-panel">
          <h3>Thêm giờ cho buổi #{extendingSession.id}</h3>
          <div className="meta">
            Ngày {extendingSession.sessionDate} · Hiện tại {extendingSession.startTime} – {extendingSession.endTime} ({extendingSession.hours} giờ, đã thêm {extendingSession.extensionCount}/2 lần)
          </div>
          <form className="inline-form" onSubmit={handleExtendSubmit}>
            <label>
              Số giờ thêm{" "}
              <select value={extraHours} onChange={(e) => setExtraHours(e.target.value)}>
                <option value="1">1 giờ</option>
                <option value="2">2 giờ</option>
              </select>
            </label>
            <button type="submit">Lưu thêm giờ</button>
            <button type="button" className="secondary" onClick={() => setExtendingSession(null)}>
              Đóng
            </button>
          </form>
        </div>
      )}

      {completingSession && (() => {
        const currentStudentPoints =
          students.find((s) => s.id === completingSession.student?.id)?.points ??
          completingSession.student?.points ??
          0;
        const parsedActual =
          completeForm.actualHours.trim() === ""
            ? completingSession.hours
            : Number(completeForm.actualHours);
        const effectiveActual =
          Number.isInteger(parsedActual) && parsedActual >= 1 && parsedActual <= completingSession.hours
            ? parsedActual
            : completingSession.hours;
        const missingHours = completingSession.hours - effectiveActual;
        const estimatedTotal =
          completingSession.price +
          completingSession.extensionFee -
          missingHours * (completingSession.tutor?.hourlyRate || 0);
        const estimatedMaxPoints = Math.floor((estimatedTotal * 30) / 100000);
        return (
          <div className="card" data-testid="complete-panel">
            <h3>Hoàn thành buổi #{completingSession.id}</h3>
            <div className="meta">
              Học viên: {completingSession.student?.name} (hiện có {currentStudentPoints} điểm)
              · Tổng dự kiến: {money(estimatedTotal)} · Tối đa 30%: {estimatedMaxPoints} điểm · Thời lượng: {completingSession.hours} giờ
            </div>
            <form className="inline-form" onSubmit={handleCompleteSubmit}>
              <label>
                Điểm muốn dùng{" "}
                <input
                  type="number"
                  min="0"
                  name="pointsToUse"
                  value={completeForm.pointsToUse}
                  onChange={(e) => setCompleteForm({ ...completeForm, pointsToUse: e.target.value })}
                />
              </label>
              <label>
                Số giờ thực học (actualHours, tùy chọn){" "}
                <input
                  type="number"
                  min="1"
                  max={completingSession.hours}
                  name="actualHours"
                  placeholder={`Mặc định ${completingSession.hours}`}
                  value={completeForm.actualHours}
                  onChange={(e) => setCompleteForm({ ...completeForm, actualHours: e.target.value })}
                />
              </label>
              <button type="submit">Xác nhận hoàn thành</button>
              <button type="button" className="secondary" onClick={() => setCompletingSession(null)}>
                Đóng
              </button>
            </form>
          </div>
        );
      })()}

      {historyPanel && (
        <div className="card" data-testid="history-panel">
          <div className="panel-header">
            <h3>Lịch sử thêm giờ – Buổi #{historyPanel.sessionId}</h3>
            <button type="button" className="secondary" onClick={() => setHistoryPanel(null)}>
              Đóng
            </button>
          </div>
          {historyPanel.extensions.length === 0 ? (
            <div className="meta">Chưa có lịch sử thêm giờ cho buổi này.</div>
          ) : (
            <table>
              <thead>
                <tr>
                  <th>Lần</th><th>Giờ kết thúc cũ</th><th>Giờ kết thúc mới</th><th>Số giờ thêm</th><th>Phí thêm giờ</th><th>Ngày thêm</th>
                </tr>
              </thead>
              <tbody>
                {historyPanel.extensions.map((item, idx) => (
                  <tr key={item.id}>
                    <td>{idx + 1}</td>
                    <td>{item.oldEndTime}</td>
                    <td>{item.newEndTime}</td>
                    <td>+{item.extraHours} giờ</td>
                    <td>{money(item.fee)}</td>
                    <td>{item.createdDate}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      )}

      <div className="card" data-testid="report-panel">
        <h3>Báo cáo tổng hợp</h3>
        <form className="inline-form" onSubmit={handleFetchReport}>
          <label>
            Từ ngày{" "}
            <input
              type="date"
              name="reportFrom"
              value={reportRange.from}
              onChange={(e) => setReportRange({ ...reportRange, from: e.target.value })}
            />
          </label>
          <label>
            Đến ngày{" "}
            <input
              type="date"
              name="reportTo"
              value={reportRange.to}
              onChange={(e) => setReportRange({ ...reportRange, to: e.target.value })}
            />
          </label>
          <button type="submit">Xem báo cáo</button>
        </form>
        {reportData && (
          <div className="report-grid" data-testid="report-result">
            <div className="stat-box"><span>Hoàn thành</span><strong>{reportData.completedCount}</strong></div>
            <div className="stat-box"><span>Đã huỷ</span><strong>{reportData.cancelledCount}</strong></div>
            <div className="stat-box"><span>Doanh thu</span><strong>{money(reportData.totalRevenue)}</strong></div>
            <div className="stat-box"><span>Tỷ lệ huỷ</span><strong>{reportData.cancelRate}%</strong></div>
          </div>
        )}
      </div>
    </div>
  );
}
