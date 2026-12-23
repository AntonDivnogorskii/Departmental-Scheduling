import { useEffect, useState } from 'react';
import { http, type ServerData } from './api/http';
import { roles } from './types';
import type { Role, User } from './types';
import Schedule from './pages/Schedule';
import Workloads from './pages/Workloads';
import Catalogs from './pages/Catalogs';
import Runs from './pages/Runs';
import TeacherAccounts from './pages/TeacherAccounts';

const navigation: Record<Role, string[]> = {
  planner: ['Расписание', 'Моё расписание', 'Запуски расчёта', 'Конфликты', 'Учётные записи', 'Учебная нагрузка', 'Справочники', 'Календарь', 'Ограничения'],
  dispatcher: ['Учебная нагрузка', 'Расписание', 'Моё расписание', 'Справочники'],
  teacher: ['Моё расписание'],
};
const roleKeys: Role[] = ['planner', 'dispatcher', 'teacher'];

export default function App() {
  const [user, setUser] = useState<User | null>(null);
  const [checking, setChecking] = useState(true);
  const [registering, setRegistering] = useState(false);
  const [role, setRole] = useState<Role>('planner');
  const [name, setName] = useState('');
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [subjects, setSubjects] = useState('');
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    let active = true;
    http.session().then(account => { if (active) setUser(account); })
      .catch(() => { if (active) setError('Не удалось проверить сеанс.'); })
      .finally(() => { if (active) setChecking(false); });
    return () => { active = false; };
  }, []);

  function switchMode(next: boolean) {
    setRegistering(next);
    if (next) setRole('teacher');
    setError('');
    setNotice('');
    setPassword('');
  }

  async function submit() {
    setBusy(true);
    setError('');
    setNotice('');
    try {
      if (registering) {
        await http.register(name, username, password, subjects);
        switchMode(false);
        setNotice('Учётная запись создана. Войдите как преподаватель.');
      } else {
        setUser(await http.login(username, password, role));
        setPassword('');
      }
    } catch (failure) {
      setError((failure as Error).message);
    } finally {
      setBusy(false);
    }
  }

  if (checking) return <div className="login"><p role="status">Проверка сеанса…</p></div>;
  if (user) {
    return <Workspace user={user} logout={() => {
      void http.logout().then(() => { setUser(null); setPassword(''); })
        .catch(() => { void http.session().then(account => { if (!account) setUser(null); }); });
    }} />;
  }

  return <div className="login">
    <form onSubmit={event => { event.preventDefault(); void submit(); }}>
      <div className="brand">СПбГТИ (ТУ) · САПР</div>
      <h1>{registering ? 'Регистрация' : 'Вход в систему'}</h1>
      <div className="role-selector" role="group" aria-label="Роль"
        style={{ '--selected-role': roleKeys.indexOf(role) } as React.CSSProperties}>
        {roleKeys.map(key => <button key={key} type="button" aria-pressed={key === role}
          disabled={busy || (registering && key !== 'teacher')}
          onClick={() => { setRole(key); setError(''); }}>{roles[key]}</button>)}
      </div>
      {registering && <label>ФИО
        <input required maxLength={255} autoComplete="name" disabled={busy} value={name}
          onChange={event => setName(event.target.value)} />
      </label>}
      <label>Логин
        <input required maxLength={40} autoComplete="username" disabled={busy} value={username}
          onChange={event => setUsername(event.target.value)} />
      </label>
      <label>Пароль
        <input required minLength={registering ? 8 : undefined} maxLength={72} type="password"
          autoComplete={registering ? 'new-password' : 'current-password'} disabled={busy}
          value={password} onChange={event => setPassword(event.target.value)} />
      </label>
      {registering && <label>Какие предметы ведёте
        <textarea required maxLength={500} disabled={busy} value={subjects}
          onChange={event => setSubjects(event.target.value)} />
      </label>}
      {error && <p className="error" role="alert">{error}</p>}
      {notice && <p role="status">{notice}</p>}
      <button disabled={busy}>{registering ? 'Создать учётную запись' : 'Войти'}</button>
      <button type="button" className="secondary" disabled={busy} onClick={() => switchMode(!registering)}>
        {registering ? 'Вернуться ко входу' : 'Регистрация преподавателя'}
      </button>
      {!registering && import.meta.env.DEV && <small>
        Стартовые учётные записи (логин и пароль совпадают)<br />
        Планировщик: <code>planirovshik</code><br />
        Диспетчер: <code>dispetcher</code><br />
        Корниенко: <code>kornienko</code><br />
        Плонский: <code>plonskii</code>
      </small>}
    </form>
  </div>;
}

function Workspace({ user, logout }: { user: User; logout: () => void }) {
  const { role } = user;
  const [db, setDb] = useState<ServerData | null>(null);
  const [page, setPage] = useState(navigation[role][0]);
  const personal = role === 'teacher' || page === 'Моё расписание';
  const [selectedRunId, setSelectedRunId] = useState<number>();
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  async function reload() {
    setLoading(true);
    setError('');
    try {
      setDb(await http.data(role));
    } catch (failure) {
      setError((failure as Error).message);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => { void reload(); }, []);

  const scheduleUser: User = personal ? { ...user, role: 'teacher' } : user;
  const plannerRun = db?.runs.find(run => run.id === selectedRunId)
    ?? db?.runs.find(run => run.params.source === 'semester_pattern')
    ?? db?.runs.find(run => !run.approved && run.status === 'FINISHED')
    ?? db?.runs.find(run => run.approved) ?? db?.runs[0];
  const activeRun = role === 'planner' && !personal ? plannerRun : db?.runs.find(run => run.approved);

  return (
    <div className="shell">
      <aside>
        <div className="brand">САПР / Расписание</div>
        {navigation[role].map(name => (
          <button key={name} className={page === name ? 'active' : ''} onClick={() => setPage(name)}>
            {role === 'teacher' ? 'Моё расписание' : name}
          </button>
        ))}
      </aside>
      <main>
        <header>
          <span>Информационная система кафедры</span>
          <div className="actions">
            <span>{user.name} · {roles[role]}</span>
            <button type="button" className="secondary" onClick={logout}>Выйти</button>
          </div>
        </header>
        <section className="content">
          {error && <div className="panel error" role="alert">
            <p>{error}</p>
            <button disabled={loading} onClick={() => void reload()}>Повторить загрузку</button>
          </div>}
          {!db && !error && <p role="status">Загрузка данных…</p>}
          {db && (
            (page === 'Расписание' || personal) ? (
              <Schedule key={JSON.stringify([activeRun?.id, personal])} db={db} user={scheduleUser} run={activeRun} reload={reload} />
            ) : page === 'Учётные записи' ? (
              <TeacherAccounts db={db} />
            ) : page === 'Учебная нагрузка' ? (
              <Workloads db={db} editable={role === 'dispatcher'} reload={reload} />
            ) : page === 'Запуски расчёта' || page === 'Конфликты' ? (
              <Runs key={page} db={db} run={plannerRun} reload={reload} conflictsOnly={page === 'Конфликты'}
                select={setSelectedRunId} open={id => { setSelectedRunId(id); setPage('Расписание'); }} />
            ) : (
              <Catalogs key={page} db={db} page={page} reload={reload} editable={role === 'planner'} />
            )
          )}
        </section>
      </main>
    </div>
  );
}
