import { useEffect, useState } from 'react';
import { http, type ServerData, type TeacherAccount } from '../api/http';
import { nameOf } from '../types';

export default function TeacherAccounts({ db }: { db: ServerData }) {
  const [accounts, setAccounts] = useState<TeacherAccount[]>([]);
  const [selection, setSelection] = useState<Record<string, number>>({});
  const [busy, setBusy] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  useEffect(() => {
    let active = true;
    http.teacherAccounts().then(rows => { if (active) setAccounts(rows); })
      .catch(error => { if (active) setError(error.message); })
      .finally(() => { if (active) setBusy(false); });
    return () => { active = false; };
  }, []);

  async function bind(account: TeacherAccount, id: number) {
    setBusy(true);
    setError('');
    setNotice('');
    try {
      await http.bindTeacherAccount(account.login, id);
      setAccounts(rows => rows.map(row => row.login === account.login ? { ...row, teacherId: id } : row));
      setNotice('Учётная запись привязана. Преподаватель увидит обновлённые предметы и опубликованные пары.');
    } catch (failure) {
      setError((failure as Error).message);
    } finally {
      setBusy(false);
    }
  }

  return <>
    <h1>Учётные записи преподавателей</h1>
    <p>Выберите существующую карточку с нужной учебной нагрузкой для каждой учётной записи.</p>
    {busy && <p role="status">Загрузка…</p>}
    {error && <p className="error" role="alert">{error}</p>}
    {notice && <p role="status">{notice}</p>}
    {accounts.map(account => {
      const teacherId = selection[account.login] ?? account.teacherId;
      return <section className="panel" key={account.login}>
        <h2>{account.fullName} · {account.login}</h2>
        <div className="actions">
          <label>Карточка преподавателя
            <select value={teacherId} disabled={busy}
              onChange={event => setSelection({ ...selection, [account.login]: Number(event.target.value) })}>
              {db.catalogs.teachers.map(teacher => {
                const disciplines = [...new Set(db.loads.filter(load => load.teacherId === teacher.id)
                  .map(load => nameOf(db, 'disciplines', load.disciplineId)))];
                return <option key={teacher.id} value={teacher.id}
                  disabled={accounts.some(other => other.login !== account.login && other.teacherId === teacher.id)}>
                  {teacher.fullName} · {disciplines.length ? disciplines.join(', ') : 'без нагрузки'}
                </option>;
              })}
            </select>
          </label>
          <button type="button" disabled={busy || teacherId === account.teacherId}
            onClick={() => void bind(account, teacherId)}>Сохранить привязку</button>
        </div>
      </section>;
    })}
  </>;
}
