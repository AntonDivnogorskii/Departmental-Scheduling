import { useEffect, useState } from 'react';
import { nameOf } from '../types';
import { http, isPreparedRun, type Conflict, type Move, type ScheduledLesson, type ServerData, type SolverRun } from '../api/http';
import type { User } from '../types';

const filters = { groups: 'groupId', teachers: 'teacherId', rooms: 'roomId' } as const;
type Filter = keyof typeof filters | 'all';
const weekdays = ['Пн', 'Вт', 'Ср', 'Чт', 'Пт', 'Сб', 'Вс'];

function addDays(date: string, days: number) {
  const value = new Date(`${date}T00:00:00Z`);
  value.setUTCDate(value.getUTCDate() + days);
  return value.toISOString().slice(0, 10);
}

function monday(date: string) {
  return addDays(date, -((new Date(`${date}T00:00:00Z`).getUTCDay() + 6) % 7));
}

export default function Schedule({ db, user, run, reload }: {
  db: ServerData;
  user: User;
  run?: SolverRun;
  reload: () => Promise<void>;
}) {
  const today = new Date().toLocaleDateString('sv-SE');
  const calendar = db.catalogs.calendar;
  const calendarDates = calendar.map(row => String(row.dayDate)).sort();
  const first = typeof run?.params.from === 'string' ? run.params.from : calendarDates[0];
  const last = typeof run?.params.to === 'string' ? run.params.to : calendarDates.at(-1);
  const initialDay = first && last && (today < first || today > last) ? first : today;
  const [week, setWeek] = useState(() => monday(initialDay));
  const [filter, setFilter] = useState<Filter>(user.role === 'dispatcher' ? 'all' : 'groups');
  const [filterId, setFilterId] = useState<number>();
  const [selected, setSelected] = useState<ScheduledLesson | null>(null);
  const [move, setMove] = useState<Move>({ lessonDate: '', timeSlotId: 0, roomId: 0 });
  const [result, setResult] = useState<{ key: string; lessons: ScheduledLesson[]; unplaced: ScheduledLesson[] }>();
  const [preview, setPreview] = useState<Conflict[]>();
  const [error, setError] = useState('');
  const [loadError, setLoadError] = useState<{ key: string; message: string }>();
  const [busy, setBusy] = useState(false);
  const [revision, setRevision] = useState(0);

  const runId = run?.id;
  const editable = user.role === 'planner' && run?.status === 'FINISHED' && !run.approved;
  const filterRows = filter === 'all' ? [] : db.catalogs[filter];
  const filterValue = filterRows.find(row => row.id === filterId)?.id ?? filterRows[0]?.id;
  const teacher = user.role === 'teacher';
  const queryKey = teacher ? 'teacherId' : filter === 'all' ? undefined : filters[filter];
  const queryId = teacher ? user.teacherId : filterValue;
  const weekEnd = addDays(week, 6);
  const query = JSON.stringify([runId, week, queryKey, queryId, editable, revision]);

  useEffect(() => {
    if (!runId) return;
    let active = true;
    const lessons = teacher ? http.myLessons(week, weekEnd)
      : queryKey === undefined ? http.lessons(runId, week, weekEnd)
      : queryId === undefined ? Promise.resolve([])
        : http.lessons(runId, week, weekEnd, { key: queryKey, id: queryId });
    Promise.all([lessons, editable ? http.unplaced(runId) : Promise.resolve([])])
      .then(([placed, unplaced]) => {
        if (active) setResult({ key: query, lessons: placed, unplaced });
      })
      .catch(failure => {
        if (active) setLoadError({ key: query, message: (failure as Error).message });
      });
    return () => { active = false; };
  }, [runId, week, weekEnd, queryId, queryKey, editable, query, teacher]);

  const subjects = [...new Set(db.loads.filter(load => load.teacherId === user.teacherId)
    .map(load => nameOf(db, 'disciplines', load.disciplineId)))];
  const ownSubjects = teacher && subjects.length > 0 && <p>Дисциплины по нагрузке: {subjects.join(', ')}.</p>;

  if (!run) return <><h1>{teacher ? 'Моё расписание' : 'Расписание'}</h1>{ownSubjects}<p>{user.role === 'planner' ? 'Нет доступного расписания.' : 'Планировщик пока не утвердил расписание.'}</p></>;

  const slots = db.catalogs['time-slots'];
  const pairs = [...new Set(slots.map(slot => Number(slot.pairNumber)))].sort((a, b) => a - b);
  const dates = weekdays.map((_, index) => addDays(week, index));
  const data = result?.key === query ? result : null;
  const failure = loadError?.key === query ? loadError.message : '';
  const day = (date: string) => calendar.find(row => row.dayDate === date);
  const slotsFor = (date: string) => slots.filter(slot =>
    slot.dayOfWeek === (day(date)?.worksAsDay ?? (new Date(`${date}T00:00:00Z`).getUTCDay() || 7)));
  const loadFor = (lesson: ScheduledLesson) => db.loads.find(load => load.id === lesson.workloadId);
  const title = (lesson: ScheduledLesson) => nameOf(db, 'disciplines', loadFor(lesson)?.disciplineId ?? null);

  function open(lesson: ScheduledLesson, date = lesson.lessonDate ?? week, slot = lesson.timeSlotId) {
    setSelected(lesson);
    setMove({
      lessonDate: date,
      timeSlotId: slot ?? slotsFor(date)[0]?.id ?? 0,
      roomId: lesson.roomId ?? db.catalogs.rooms[0]?.id ?? 0,
    });
    setPreview(undefined);
    setError('');
  }

  function updateMove(next: Move) {
    setMove(next);
    setPreview(undefined);
    setError('');
  }

  async function checkMove(lesson: ScheduledLesson) {
    setBusy(true);
    setError('');
    try {
      setPreview(await http.checkMove(lesson.id, move));
    } catch (problem) {
      setError((problem as Error).message);
    } finally {
      setBusy(false);
    }
  }

  async function change(action: () => Promise<unknown>) {
    setBusy(true);
    setError('');
    try {
      await action();
      setSelected(null);
      setRevision(value => value + 1);
      await reload();
    } catch (problem) {
      setError((problem as Error).message);
    } finally {
      setBusy(false);
    }
  }

  return <>
    <h1>{teacher ? 'Моё расписание' : 'Расписание занятий'}</h1>
    {ownSubjects}
    <p>Вариант №{run.id} · {run.approved ? 'Утверждённое расписание' : isPreparedRun(run) ? 'Подготовлен к расчёту' : 'Черновик'}</p>
    {isPreparedRun(run) && <p>Ожидают размещения · {run.unplacedLessons}</p>}
    <div className="toolbar">
      <button className="secondary" aria-label="Предыдущая неделя" disabled={Boolean(first && week <= monday(first))}
        onClick={() => setWeek(addDays(week, -7))}>←</button>
      <strong>{week} — {weekEnd}</strong>
      <button className="secondary" aria-label="Следующая неделя" disabled={Boolean(last && week >= monday(last))}
        onClick={() => setWeek(addDays(week, 7))}>→</button>
      {!teacher && <>
        <select aria-label="Фильтр расписания" value={filter} onChange={event => {
          setFilter(event.target.value as Filter);
          setFilterId(undefined);
        }}>
          <option value="all">Все занятия</option>
          <option value="groups">По группам</option>
          <option value="teachers">По преподавателям</option>
          <option value="rooms">По аудиториям</option>
        </select>
        {filter !== 'all' && <select aria-label="Значение фильтра" value={filterValue ?? ''} disabled={filterValue === undefined}
          onChange={event => setFilterId(Number(event.target.value))}>
          {filterRows.map(row => <option key={row.id} value={row.id}>{nameOf(db, filter, row.id)}</option>)}
        </select>}
      </>}
    </div>
    {failure ? <div className="panel error" role="alert">
      <p>{failure}</p>
      <button onClick={() => setRevision(value => value + 1)}>Повторить загрузку</button>
    </div> : !data ? <p role="status">Загрузка занятий…</p> : <>
      <p>Занятий за показанную неделю по выбранному фильтру: {data.lessons.length}.</p>
      {!pairs.length && <p>В справочнике пока нет пар.</p>}
      {!data.lessons.length && <p>На эту неделю занятий по выбранному фильтру нет.</p>}
      {pairs.length > 0 && <div className="scheduleWrap"><table className="schedule">
        <thead><tr><th>Пара</th>{dates.map((date, index) => <th key={date}>
          {weekdays[index]}<br />{date.slice(8)}.{date.slice(5, 7)}
        </th>)}</tr></thead>
        <tbody>{pairs.map(pair => <tr key={pair}>
          <th>{pair}</th>
          {dates.map(date => {
            const slot = slotsFor(date).find(item => item.pairNumber === pair);
            const cell = data.lessons.filter(lesson => lesson.lessonDate === date && lesson.timeSlotId === slot?.id);
            return <td key={date} className={day(date)?.studyDay ? '' : 'off'}
              onDragOver={event => { if (editable && slot) event.preventDefault(); }}
              onDrop={event => {
                event.preventDefault();
                const id = Number(event.dataTransfer.getData('text/plain'));
                const lesson = [...data.lessons, ...data.unplaced].find(item => item.id === id);
                if (editable && slot && lesson && !lesson.isFixed) open(lesson, date, slot.id);
              }}>
              {slot && <small>{String(slot.startTime).slice(0, 5)}</small>}
              {cell.map(lesson => {
                const load = loadFor(lesson);
                return <button key={lesson.id} className={`lesson type${load?.lessonTypeId}`}
                  draggable={editable && !lesson.isFixed}
                  onDragStart={event => event.dataTransfer.setData('text/plain', String(lesson.id))}
                  onClick={() => open(lesson)}>
                  <strong>{title(lesson)} {lesson.isFixed ? '🔒' : ''}</strong>
                  <small>{nameOf(db, 'lesson-types', load?.lessonTypeId ?? null)} · ауд. {nameOf(db, 'rooms', lesson.roomId)}</small>
                  <small>{teacher ? load?.groupIds.map(id => nameOf(db, 'groups', id)).join(', ')
                    : nameOf(db, 'teachers', load?.teacherId ?? null)}</small>
                </button>;
              })}
            </td>;
          })}
        </tr>)}</tbody>
      </table></div>}
      {editable && <div className="panel">
        <h2>Неразмещённые занятия</h2>
        {!data.unplaced.length && <p>Все занятия размещены.</p>}
        <div className="actions">{data.unplaced.map(lesson => <button key={lesson.id} className="secondary"
          draggable={!lesson.isFixed} onDragStart={event => event.dataTransfer.setData('text/plain', String(lesson.id))}
          onClick={() => open(lesson)}>{title(lesson)} №{lesson.seqNumber}</button>)}</div>
      </div>}
    </>}
    {selected && <div className="overlay"><div className="modal">
      <h2>{title(selected)}</h2>
      <p>Аудитория · {nameOf(db, 'rooms', selected.roomId)}</p>
      {selected.unplacedReason && <p>{selected.unplacedReason}</p>}
      {editable && <>
        <label>Дата<input type="date" disabled={busy || selected.isFixed} value={move.lessonDate}
          onChange={event => updateMove({ ...move, lessonDate: event.target.value,
            timeSlotId: slotsFor(event.target.value)[0]?.id ?? 0 })} /></label>
        <label>Пара<select disabled={busy || selected.isFixed} value={move.timeSlotId || ''}
          onChange={event => updateMove({ ...move, timeSlotId: Number(event.target.value) })}>
          <option value="">Выберите пару</option>
          {slotsFor(move.lessonDate).map(slot => <option key={slot.id} value={slot.id}>{slot.pairNumber} · {slot.startTime}</option>)}
        </select></label>
        <label>Аудитория<select disabled={busy || selected.isFixed} value={move.roomId || ''}
          onChange={event => updateMove({ ...move, roomId: Number(event.target.value) })}>
          <option value="">Выберите аудиторию</option>
          {db.catalogs.rooms.map(room => <option key={room.id} value={room.id}>{room.number}</option>)}
        </select></label>
        {preview?.length === 0 && <p>Конфликтов нет.</p>}
        {preview?.map((conflict, index) => <p key={index} className={conflict.hard ? 'error' : 'muted'}>
          {conflict.hard ? 'Конфликт' : 'Предупреждение'} · {conflict.message}
        </p>)}
        <div className="actions">
          <button className="secondary" disabled={busy || selected.isFixed || !move.lessonDate || !move.timeSlotId || !move.roomId}
            onClick={() => void checkMove(selected)}>Проверить перенос</button>
          <button disabled={busy || selected.isFixed || !move.lessonDate || !move.timeSlotId || !move.roomId || preview?.some(item => item.hard)}
            onClick={() => void change(() => http.move(selected.id, move))}>Сохранить перенос</button>
          <button className="secondary" disabled={busy || !selected.lessonDate}
            onClick={() => void change(() => http.action(selected.id, selected.isFixed ? 'unfix' : 'fix'))}>
            {selected.isFixed ? 'Снять фиксацию' : 'Зафиксировать'}
          </button>
          <button className="danger" disabled={busy || selected.isFixed || !selected.lessonDate}
            onClick={() => void change(() => http.action(selected.id, 'unplace'))}>Снять с расписания</button>
        </div>
      </>}
      {error && <p className="error" role="alert">{error}</p>}
      <button className="secondary" disabled={busy} onClick={() => setSelected(null)}>Закрыть</button>
    </div></div>}
  </>;
}
