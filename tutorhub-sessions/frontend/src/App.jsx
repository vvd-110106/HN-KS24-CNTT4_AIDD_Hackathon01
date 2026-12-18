import { useEffect, useState } from "react";
import {
  confirmSession,
  createSession,
  extendSession,
  fetchHealth,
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

  async function refreshList(nextFilters = filters) {
    try {
      const [healthData, sessionsData] = await Promise.all([fetchHealth(), fetchSessions(nextFilters)]);
      setToday(healthData.today);
      setSessions(sessionsData.sessions);
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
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
              <option key={student.id} value={student.id}>{student.name}</option>
            ))}
          </select>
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
    </div>
  );
}
