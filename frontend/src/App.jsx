import { startTransition, useDeferredValue, useEffect, useMemo, useState } from "react";

const seededUsers = [
  { label: "Admin", username: "admin1", role: "ADMIN", summary: "Manages records, users, and operational controls." },
  { label: "Analyst", username: "analyst1", role: "ANALYST", summary: "Reviews trends, summaries, and recent activity." },
  { label: "Viewer", username: "viewer1", role: "VIEWER", summary: "Monitors dashboard data with read-only access." }
];

const emptyRecordForm = { amount: "", type: "EXPENSE", category: "", recordDate: "", notes: "" };
const emptyUserForm = { username: "", fullName: "", role: "ANALYST", active: true };

const workspaceTabs = [
  { id: "overview", label: "Overview" },
  { id: "activity", label: "Activity" },
  { id: "controls", label: "Controls" },
  { id: "team", label: "Team" }
];

function currency(value) {
  return new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 2
  }).format(Number(value || 0));
}

async function apiFetch(path, options = {}, token) {
  const headers = { "Content-Type": "application/json", ...(options.headers || {}) };
  if (token) headers.Authorization = `Bearer ${token}`;

  const response = await fetch(path, { ...options, headers });
  if (response.status === 204) return null;

  const payload = await response.json().catch(() => null);
  if (!response.ok) throw new Error(payload?.message || `Request failed with status ${response.status}`);
  return payload;
}

function SectionHeader({ eyebrow, title, detail, action }) {
  return (
    <div className="section-header">
      <div>
        <p className="eyebrow">{eyebrow}</p>
        <h2>{title}</h2>
        {detail ? <p className="section-detail">{detail}</p> : null}
      </div>
      {action ? <div className="section-header-action">{action}</div> : null}
    </div>
  );
}

function StatCard({ label, value, note, tone }) {
  return (
    <article className={`stat-card stat-card--${tone}`}>
      <span>{label}</span>
      <strong>{value}</strong>
      <small>{note}</small>
    </article>
  );
}

function JourneyStep({ index, title, description, active }) {
  return (
    <div className={`journey-step ${active ? "journey-step--active" : ""}`}>
      <div className="journey-index">0{index}</div>
      <div>
        <strong>{title}</strong>
        <p>{description}</p>
      </div>
    </div>
  );
}

function TrendBar({ trend }) {
  const base = Math.max(Number(trend.income), Number(trend.expense), 1);
  const incomeWidth = (Number(trend.income) / base) * 100;
  const expenseWidth = (Number(trend.expense) / base) * 100;

  return (
    <article className="trend-card">
      <div className="trend-card-head">
        <strong>{trend.period}</strong>
        <span>Net {currency(trend.net)}</span>
      </div>
      <div className="trend-stack">
        <div className="trend-line">
          <label>Income</label>
          <div className="line-track">
            <div className="line-fill line-fill--income" style={{ width: `${Math.max(incomeWidth, 8)}%` }} />
          </div>
        </div>
        <div className="trend-line">
          <label>Expense</label>
          <div className="line-track">
            <div className="line-fill line-fill--expense" style={{ width: `${Math.max(expenseWidth, 8)}%` }} />
          </div>
        </div>
      </div>
    </article>
  );
}

function RecordRow({ record, isAdmin, onEdit, onDelete }) {
  return (
    <article className="record-row">
      <div className="record-row-main">
        <div className="record-row-top">
          <strong>{record.category}</strong>
          <span className={`pill pill--${record.type.toLowerCase()}`}>{record.type}</span>
        </div>
        <p>{record.notes || "No supporting note added for this entry."}</p>
        <div className="record-row-meta">
          <span>{record.recordDate}</span>
          <span>{currency(record.amount)}</span>
          <span>Source user #{record.createdByUserId ?? "N/A"}</span>
        </div>
      </div>
      {isAdmin ? (
        <div className="record-row-actions">
          <button type="button" className="button button--ghost" onClick={() => onEdit(record)}>
            Edit
          </button>
          <button type="button" className="button button--danger" onClick={() => onDelete(record.id)}>
            Delete
          </button>
        </div>
      ) : null}
    </article>
  );
}

export default function App() {
  const [token, setToken] = useState("");
  const [currentUser, setCurrentUser] = useState(null);
  const [records, setRecords] = useState([]);
  const [summary, setSummary] = useState(null);
  const [users, setUsers] = useState([]);
  const [recordForm, setRecordForm] = useState(emptyRecordForm);
  const [userForm, setUserForm] = useState(emptyUserForm);
  const [filters, setFilters] = useState({ category: "", type: "", startDate: "", endDate: "" });
  const [editingRecordId, setEditingRecordId] = useState(null);
  const [activeTab, setActiveTab] = useState("overview");
  const [loading, setLoading] = useState(false);
  const [pageError, setPageError] = useState("");
  const [banner, setBanner] = useState("Choose a workspace and walk through the complete finance flow.");

  const deferredCategory = useDeferredValue(filters.category);
  const isAdmin = currentUser?.role === "ADMIN";
  const canReadSummary = currentUser && ["ADMIN", "ANALYST"].includes(currentUser.role);

  const queryString = useMemo(() => {
    const params = new URLSearchParams();
    if (deferredCategory) params.set("category", deferredCategory);
    if (filters.type) params.set("type", filters.type);
    if (filters.startDate) params.set("startDate", filters.startDate);
    if (filters.endDate) params.set("endDate", filters.endDate);
    params.set("limit", "25");
    params.set("offset", "0");
    return params.toString();
  }, [deferredCategory, filters.endDate, filters.startDate, filters.type]);

  useEffect(() => {
    if (!token || !currentUser) return;
    void refreshData();
  }, [token, currentUser, queryString]);

  async function refreshData() {
    setLoading(true);
    setPageError("");
    try {
      const [recordData, summaryData, userData] = await Promise.all([
        apiFetch(`/records?${queryString}`, {}, token),
        canReadSummary ? apiFetch("/dashboard/summary", {}, token) : Promise.resolve(null),
        isAdmin ? apiFetch("/users", {}, token) : Promise.resolve([])
      ]);
      startTransition(() => {
        setRecords(recordData || []);
        setSummary(summaryData);
        setUsers(userData || []);
      });
    } catch (error) {
      setPageError(error.message);
    } finally {
      setLoading(false);
    }
  }

  async function login(username) {
    setLoading(true);
    setPageError("");
    try {
      const payload = await apiFetch("/auth/login", { method: "POST", body: JSON.stringify({ username }) });
      startTransition(() => {
        setToken(payload.accessToken);
        setCurrentUser(payload.user);
        setActiveTab("overview");
        setBanner(`Signed in as ${payload.user.fullName}. Workspace permissions are now active.`);
      });
    } catch (error) {
      setPageError(error.message);
    } finally {
      setLoading(false);
    }
  }

  function logout() {
    setToken("");
    setCurrentUser(null);
    setSummary(null);
    setRecords([]);
    setUsers([]);
    setEditingRecordId(null);
    setActiveTab("overview");
    setRecordForm(emptyRecordForm);
    setUserForm(emptyUserForm);
    setBanner("Session cleared. Select any seeded role to review the flow again.");
  }

  async function submitRecord(event) {
    event.preventDefault();
    setPageError("");
    const payload = { ...recordForm, amount: Number(recordForm.amount), notes: recordForm.notes || "" };
    try {
      if (editingRecordId) {
        await apiFetch(`/records/${editingRecordId}`, { method: "PATCH", body: JSON.stringify(payload) }, token);
        setBanner("Record updated successfully.");
      } else {
        await apiFetch("/records", { method: "POST", body: JSON.stringify(payload) }, token);
        setBanner("New financial record created.");
      }
      setEditingRecordId(null);
      setRecordForm(emptyRecordForm);
      setActiveTab("activity");
      await refreshData();
    } catch (error) {
      setPageError(error.message);
    }
  }

  async function deleteRecord(recordId) {
    try {
      await apiFetch(`/records/${recordId}`, { method: "DELETE" }, token);
      setBanner(`Record #${recordId} removed.`);
      await refreshData();
    } catch (error) {
      setPageError(error.message);
    }
  }

  function startEdit(record) {
    setEditingRecordId(record.id);
    setActiveTab("controls");
    setRecordForm({
      amount: String(record.amount),
      type: record.type,
      category: record.category,
      recordDate: record.recordDate,
      notes: record.notes || ""
    });
    setBanner(`Editing ${record.category} from ${record.recordDate}.`);
  }

  async function submitUser(event) {
    event.preventDefault();
    setPageError("");
    try {
      await apiFetch("/users", { method: "POST", body: JSON.stringify(userForm) }, token);
      setUserForm(emptyUserForm);
      setBanner("New team member added to the workspace.");
      setActiveTab("team");
      await refreshData();
    } catch (error) {
      setPageError(error.message);
    }
  }

  async function toggleUser(user) {
    try {
      await apiFetch(`/users/${user.id}`, { method: "PATCH", body: JSON.stringify({ active: !user.active }) }, token);
      setBanner(`${user.fullName} is now ${user.active ? "inactive" : "active"}.`);
      await refreshData();
    } catch (error) {
      setPageError(error.message);
    }
  }

  const recentRecords = records.slice(0, 5);
  const allowedTabs = workspaceTabs.filter((tab) => {
    if (tab.id === "team") return isAdmin;
    if (tab.id === "controls") return isAdmin;
    return true;
  });

  return (
    <div className="app-shell">
      <div className="backdrop backdrop--left" />
      <div className="backdrop backdrop--right" />
      <div className="grid-overlay" />

      <header className="site-header">
        <div className="brand">
          <div className="brand-mark" />
          <div>
            <strong>zorvyn</strong>
            <span>fintech workspace</span>
          </div>
        </div>
        <nav className="site-nav">
          <a href="#home">Home</a>
          <a href="#workspace">Workspace</a>
          <a href="/swagger-ui/index.html" target="_blank" rel="noreferrer">API Docs</a>
          <a href="/v3/api-docs" target="_blank" rel="noreferrer">OpenAPI</a>
        </nav>
        <div className="header-cta">
          {currentUser ? (
            <button type="button" className="button button--primary" onClick={logout}>Logout</button>
          ) : (
            <a className="button button--primary" href="#workspace">Enter Workspace</a>
          )}
        </div>
      </header>

      <section className="hero" id="home">
        <div className="hero-copy">
          <div className="hero-badge">Trusted by finance teams managing role-based operations</div>
          <h1>
            Building <span>secure</span>, <span>compliant</span>, and <span>intelligent</span> financial operations.
          </h1>
          <p>
            A production-style finance workspace where a client signs in, reviews business health, inspects
            transactions, and performs only the actions their role allows.
          </p>
          <div className="hero-actions">
            <a className="button button--primary" href="#workspace">Launch Demo Flow</a>
            <a className="button button--ghost" href="/h2-console" target="_blank" rel="noreferrer">Open Database</a>
          </div>
        </div>

        <div className="hero-aside">
          <SectionHeader
            eyebrow="Journey"
            title="How the client flow works"
            detail="This mirrors a realistic product journey instead of a loose dashboard layout."
          />
          <div className="journey-list">
            <JourneyStep index={1} title="Authenticate" description="Client signs in with a permitted role." active={!currentUser} />
            <JourneyStep index={2} title="Review health" description="Overview surfaces summaries, trends, and balance movement." active={currentUser && activeTab === "overview"} />
            <JourneyStep index={3} title="Operate" description="Records are filtered, inspected, and updated only when allowed." active={currentUser && activeTab === "activity"} />
            <JourneyStep index={4} title="Govern" description="Admins manage access and operational controls from one place." active={currentUser && (activeTab === "controls" || activeTab === "team")} />
          </div>
        </div>
      </section>

      <section className="workspace-intro" id="workspace">
        <div className="workspace-card workspace-card--access">
          <SectionHeader
            eyebrow="Access Layer"
            title={currentUser ? `${currentUser.fullName} is inside the workspace` : "Select a client role"}
            detail={
              currentUser
                ? `${currentUser.role} permissions are active and shaping the entire interface.`
                : "Use seeded roles to demonstrate how production access control changes the user journey."
            }
          />
          <div className="role-grid">
            {seededUsers.map((user) => (
              <button key={user.username} type="button" className="role-card" onClick={() => login(user.username)}>
                <span>{user.label}</span>
                <strong>{user.role}</strong>
                <p>{user.summary}</p>
              </button>
            ))}
          </div>
        </div>

        <div className="workspace-card workspace-card--status">
          <SectionHeader eyebrow="Live Status" title="Workspace signal" detail="Real-time feedback for the current session and API sync state." />
          <div className="status-panel">
            <strong>{banner}</strong>
            <div className="status-meta">
              <span>{loading ? "Syncing backend data" : "Connected and ready"}</span>
              <span>{currentUser ? `${currentUser.role} mode` : "Signed out"}</span>
            </div>
          </div>
          {pageError ? <div className="error-panel">{pageError}</div> : null}
        </div>
      </section>

      {currentUser ? (
        <section className="workspace-shell">
          <aside className="workspace-sidebar">
            <div className="workspace-user">
              <p className="eyebrow">Signed In</p>
              <strong>{currentUser.fullName}</strong>
              <span>{currentUser.username} | {currentUser.role}</span>
            </div>

            <div className="workspace-tabs">
              {allowedTabs.map((tab) => (
                <button
                  key={tab.id}
                  type="button"
                  className={`tab-button ${activeTab === tab.id ? "tab-button--active" : ""}`}
                  onClick={() => setActiveTab(tab.id)}
                >
                  {tab.label}
                </button>
              ))}
            </div>

            <div className="sidebar-note">
              <p className="eyebrow">Production Flow</p>
              <strong>One login, one workspace, role-aware actions.</strong>
              <p>Viewer sees read-only data, analyst sees insights, admin sees control surfaces.</p>
            </div>
          </aside>

          <div className="workspace-main">
            {activeTab === "overview" ? (
              <>
                {summary ? (
                  <section className="stats-grid">
                    <StatCard label="Total Income" value={currency(summary.totalIncome)} note="All credited entries" tone="income" />
                    <StatCard label="Total Expenses" value={currency(summary.totalExpenses)} note="All debited entries" tone="expense" />
                    <StatCard label="Net Balance" value={currency(summary.netBalance)} note="Current operating position" tone="balance" />
                    <StatCard label="Tracked Records" value={summary.recordCount} note="Visible in this workspace" tone="neutral" />
                  </section>
                ) : (
                  <section className="empty-panel">
                    <h3>Summary access is not available for this role.</h3>
                    <p>Use Analyst or Admin to review dashboards and financial insights.</p>
                  </section>
                )}

                <section className="content-grid">
                  <div className="content-panel">
                    <SectionHeader eyebrow="Performance" title="Monthly financial movement" detail="Backend-generated trends presented in a product-friendly format." />
                    <div className="trend-list">
                      {(summary?.monthlyTrends || []).map((trend) => <TrendBar key={trend.period} trend={trend} />)}
                    </div>
                  </div>
                  <div className="content-panel">
                    <SectionHeader eyebrow="Recent Activity" title="Latest records" detail="A quick scan of what changed most recently." />
                    <div className="summary-list">
                      {recentRecords.map((record) => (
                        <div key={record.id} className="summary-list-item">
                          <strong>{record.category}</strong>
                          <span>{record.recordDate}</span>
                          <em>{currency(record.amount)}</em>
                        </div>
                      ))}
                      {recentRecords.length === 0 ? <p className="empty-copy">No recent records available.</p> : null}
                    </div>
                  </div>
                </section>

                <section className="content-grid">
                  <div className="content-panel">
                    <SectionHeader eyebrow="Breakdown" title="Category totals" detail="High-level spending and income concentration." />
                    <div className="category-list">
                      {(summary?.categoryBreakdown || []).slice(0, 6).map((item) => (
                        <div key={`${item.category}-${item.type}`} className="category-item">
                          <div>
                            <strong>{item.category}</strong>
                            <span>{item.type}</span>
                          </div>
                          <em>{currency(item.total)}</em>
                        </div>
                      ))}
                    </div>
                  </div>
                  <div className="content-panel">
                    <SectionHeader eyebrow="Workspace Rules" title="Role permissions" detail="The interface adapts to the same access control enforced by the backend." />
                    <div className="policy-list">
                      <div className="policy-item"><strong>Viewer</strong><span>Read records and monitor dashboard state.</span></div>
                      <div className="policy-item"><strong>Analyst</strong><span>Inspect records, insights, and aggregated summaries.</span></div>
                      <div className="policy-item"><strong>Admin</strong><span>Create records, update users, and manage operations end to end.</span></div>
                    </div>
                  </div>
                </section>
              </>
            ) : null}

            {activeTab === "activity" ? (
              <section className="content-panel">
                <SectionHeader
                  eyebrow="Activity Center"
                  title="Transaction records"
                  detail="Clients usually land here after reviewing the overview. Filters help narrow the operational list."
                />
                <div className="filters">
                  <input
                    value={filters.category}
                    onChange={(event) => setFilters((prev) => ({ ...prev, category: event.target.value }))}
                    placeholder="Category"
                  />
                  <select value={filters.type} onChange={(event) => setFilters((prev) => ({ ...prev, type: event.target.value }))}>
                    <option value="">All types</option>
                    <option value="INCOME">Income</option>
                    <option value="EXPENSE">Expense</option>
                  </select>
                  <input
                    type="date"
                    value={filters.startDate}
                    onChange={(event) => setFilters((prev) => ({ ...prev, startDate: event.target.value }))}
                  />
                  <input
                    type="date"
                    value={filters.endDate}
                    onChange={(event) => setFilters((prev) => ({ ...prev, endDate: event.target.value }))}
                  />
                </div>

                <div className="record-list">
                  {records.map((record) => (
                    <RecordRow
                      key={record.id}
                      record={record}
                      isAdmin={isAdmin}
                      onEdit={startEdit}
                      onDelete={deleteRecord}
                    />
                  ))}
                  {records.length === 0 ? <p className="empty-copy">No records match the current filters.</p> : null}
                </div>
              </section>
            ) : null}

            {activeTab === "controls" && isAdmin ? (
              <section className="content-grid">
                <div className="content-panel">
                  <SectionHeader
                    eyebrow="Operational Control"
                    title={editingRecordId ? "Edit financial record" : "Create new record"}
                    detail="This is the admin-only write path for production-style finance operations."
                  />
                  <form className="form-stack" onSubmit={submitRecord}>
                    <div className="form-grid">
                      <input
                        type="number"
                        step="0.01"
                        placeholder="Amount"
                        value={recordForm.amount}
                        onChange={(event) => setRecordForm((prev) => ({ ...prev, amount: event.target.value }))}
                        required
                      />
                      <select
                        value={recordForm.type}
                        onChange={(event) => setRecordForm((prev) => ({ ...prev, type: event.target.value }))}
                      >
                        <option value="EXPENSE">Expense</option>
                        <option value="INCOME">Income</option>
                      </select>
                      <input
                        placeholder="Category"
                        value={recordForm.category}
                        onChange={(event) => setRecordForm((prev) => ({ ...prev, category: event.target.value }))}
                        required
                      />
                      <input
                        type="date"
                        value={recordForm.recordDate}
                        onChange={(event) => setRecordForm((prev) => ({ ...prev, recordDate: event.target.value }))}
                        required
                      />
                    </div>
                    <textarea
                      rows="4"
                      placeholder="Notes"
                      value={recordForm.notes}
                      onChange={(event) => setRecordForm((prev) => ({ ...prev, notes: event.target.value }))}
                    />
                    <div className="button-row">
                      <button type="submit" className="button button--primary">
                        {editingRecordId ? "Save changes" : "Create record"}
                      </button>
                      {editingRecordId ? (
                        <button
                          type="button"
                          className="button button--ghost"
                          onClick={() => {
                            setEditingRecordId(null);
                            setRecordForm(emptyRecordForm);
                          }}
                        >
                          Cancel edit
                        </button>
                      ) : null}
                    </div>
                  </form>
                </div>

                <div className="content-panel">
                  <SectionHeader
                    eyebrow="Admin Notes"
                    title="What happens here in production"
                    detail="This area mirrors the operational flow an admin would use after signing in."
                  />
                  <div className="policy-list">
                    <div className="policy-item">
                      <strong>Step 1</strong>
                      <span>Authenticate and enter the workspace with admin permissions.</span>
                    </div>
                    <div className="policy-item">
                      <strong>Step 2</strong>
                      <span>Review KPIs before creating or updating financial records.</span>
                    </div>
                    <div className="policy-item">
                      <strong>Step 3</strong>
                      <span>Apply changes, then move back to Activity to validate the result.</span>
                    </div>
                  </div>
                </div>
              </section>
            ) : null}

            {activeTab === "team" && isAdmin ? (
              <section className="content-grid">
                <div className="content-panel">
                  <SectionHeader
                    eyebrow="Access Management"
                    title="Create or update team access"
                    detail="Admins own the user lifecycle and role assignment flow."
                  />
                  <form className="form-stack" onSubmit={submitUser}>
                    <div className="form-grid">
                      <input
                        placeholder="Username"
                        value={userForm.username}
                        onChange={(event) => setUserForm((prev) => ({ ...prev, username: event.target.value }))}
                        required
                      />
                      <input
                        placeholder="Full name"
                        value={userForm.fullName}
                        onChange={(event) => setUserForm((prev) => ({ ...prev, fullName: event.target.value }))}
                        required
                      />
                      <select
                        value={userForm.role}
                        onChange={(event) => setUserForm((prev) => ({ ...prev, role: event.target.value }))}
                      >
                        <option value="VIEWER">Viewer</option>
                        <option value="ANALYST">Analyst</option>
                        <option value="ADMIN">Admin</option>
                      </select>
                      <select
                        value={String(userForm.active)}
                        onChange={(event) => setUserForm((prev) => ({ ...prev, active: event.target.value === "true" }))}
                      >
                        <option value="true">Active</option>
                        <option value="false">Inactive</option>
                      </select>
                    </div>
                    <button type="submit" className="button button--primary">
                      Add user
                    </button>
                  </form>
                </div>

                <div className="content-panel">
                  <SectionHeader
                    eyebrow="Workspace Members"
                    title="Current users"
                    detail="Toggle active status to demonstrate lifecycle management and access governance."
                  />
                  <div className="team-list">
                    {users.map((user) => (
                      <div key={user.id} className="team-row">
                        <div>
                          <strong>{user.fullName}</strong>
                          <span>
                            {user.username} | {user.role}
                          </span>
                        </div>
                        <button
                          type="button"
                          className={`button ${user.active ? "button--danger" : "button--ghost"}`}
                          onClick={() => toggleUser(user)}
                        >
                          {user.active ? "Deactivate" : "Activate"}
                        </button>
                      </div>
                    ))}
                  </div>
                </div>
              </section>
            ) : null}
          </div>
        </section>
      ) : null}
    </div>
  );
}
