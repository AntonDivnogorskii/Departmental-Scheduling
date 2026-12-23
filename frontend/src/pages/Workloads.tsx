import { useState } from 'react';
import { nameOf } from '../types';
import { http, type ServerData, type ServerLoad } from '../api/http';

const fields = [
  ['Дисциплина', 'disciplines', 'disciplineId'],
  ['Преподаватель', 'teachers', 'teacherId'],
  ['Вид занятия', 'lesson-types', 'lessonTypeId'],
  ['Тип аудитории', 'room-types', 'requiredRoomTypeId'],
] as const;

export default function Workloads({ db, editable, reload }: {
  db: ServerData;
  editable: boolean;
  reload: () => Promise<void>;
}) {
  const [draft, setDraft] = useState<ServerLoad | null>(null);
  const [search, setSearch] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const canAdd = (['disciplines', 'teachers', 'lesson-types', 'groups'] as const)
    .every(resource => db.catalogs[resource].length > 0);

  function open(load: ServerLoad) {
    setError('');
    setDraft(load);
  }

  async function change(action: () => Promise<void>) {
    setBusy(true);
    setError('');
    try {
      await action();
      setDraft(null);
      await reload();
    } catch (failure) {
      setError((failure as Error).message);
    } finally {
      setBusy(false);
    }
  }

  return <>
    <div className="heading">
      <h1>Учебная нагрузка</h1>
      {editable && <button disabled={!canAdd || busy} onClick={() => open({
        id: 0,
        disciplineId: db.catalogs.disciplines[0].id,
        teacherId: db.catalogs.teachers[0].id,
        lessonTypeId: db.catalogs['lesson-types'][0].id,
        groupIds: [],
        totalHours: 36,
        hoursPerLesson: 2,
        requiredRoomTypeId: null,
        equipment: [],
      })}>Добавить нагрузку</button>}
    </div>
    {editable && !canAdd && <p>Для добавления нагрузки заполните справочники дисциплин, преподавателей, видов занятий и групп.</p>}
    <div className="stats">
      <div>Позиций<strong>{db.loads.length}</strong></div>
      <div>Академических часов<strong>{db.loads.reduce((total, load) => total + load.totalHours, 0)}</strong></div>
    </div>
    <input aria-label="Поиск по дисциплине" placeholder="Поиск по дисциплине" value={search}
      onChange={event => setSearch(event.target.value)} />
    {error && !draft && <p className="error" role="alert">{error}</p>}
    <div className="scheduleWrap">
      <table>
        <thead><tr>{['Дисциплина', 'Преподаватель', 'Группы', 'Вид', 'Часы за семестр', ''].map(title => <th key={title}>{title}</th>)}</tr></thead>
        <tbody>
          {db.loads.filter(load => nameOf(db, 'disciplines', load.disciplineId).toLowerCase().includes(search.toLowerCase()))
            .map(load => <tr key={load.id}>
              <td>{nameOf(db, 'disciplines', load.disciplineId)}</td>
              <td>{nameOf(db, 'teachers', load.teacherId)}</td>
              <td>{load.groupIds.map(id => nameOf(db, 'groups', id)).join(', ')}</td>
              <td>{nameOf(db, 'lesson-types', load.lessonTypeId)}</td>
              <td>{load.totalHours}</td>
              <td>{editable && <div className="actions">
                <button className="secondary" disabled={busy} onClick={() => open(load)}>Изменить</button>
                <button className="danger" disabled={busy} onClick={() => {
                  if (confirm('Удалить эту позицию нагрузки?')) void change(() => http.removeLoad(load.id));
                }}>Удалить</button>
              </div>}</td>
            </tr>)}
        </tbody>
      </table>
    </div>
    {draft && <div className="overlay">
      <form className="modal" onSubmit={event => {
        event.preventDefault();
        void change(() => http.saveLoad(draft));
      }}>
        <h2>Учебная нагрузка</h2>
        {fields.map(([title, resource, field]) => <label key={field}>
          {title}
          <select value={draft[field] ?? ''} disabled={busy}
            onChange={event => setDraft({ ...draft, [field]: Number(event.target.value) || null })}>
            {field === 'requiredRoomTypeId' && <option value="">Любой</option>}
            {db.catalogs[resource].map(row => <option key={row.id} value={row.id}>{nameOf(db, resource, row.id)}</option>)}
          </select>
        </label>)}
        <div>Группы</div>
        {db.catalogs.groups.map(group => <label className="check" key={group.id}>
          <input type="checkbox" disabled={busy} checked={draft.groupIds.includes(group.id)}
            onChange={event => setDraft({
              ...draft,
              groupIds: event.target.checked ? [...draft.groupIds, group.id] : draft.groupIds.filter(id => id !== group.id),
            })} />
          {group.name}
        </label>)}
        <label>Академических часов за семестр
          <input type="number" min="1" required disabled={busy} value={draft.totalHours}
            onChange={event => setDraft({ ...draft, totalHours: Number(event.target.value) })} />
        </label>
        <label>Часов на занятие
          <input type="number" min="1" required disabled={busy} value={draft.hoursPerLesson}
            onChange={event => setDraft({ ...draft, hoursPerLesson: Number(event.target.value) })} />
        </label>
        {error && <p className="error" role="alert">{error}</p>}
        <button disabled={busy || !draft.groupIds.length || !draft.hoursPerLesson || draft.totalHours % draft.hoursPerLesson !== 0}>
          Сохранить
        </button>
        <button type="button" className="secondary" disabled={busy} onClick={() => setDraft(null)}>Отмена</button>
      </form>
    </div>}
  </>;
}
