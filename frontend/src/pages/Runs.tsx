import { useEffect, useState } from 'react';
import { nameOf } from '../types';
import { http, isPreparedRun, type Conflict, type ScheduledLesson, type ServerData, type SolverRun } from '../api/http';

type ConflictEntry = { lesson: ScheduledLesson; conflicts: Conflict[] };
const statuses: Record<string, string> = { FINISHED: 'Завершён', RUNNING: 'Выполняется', FAILED: 'Ошибка' };
const methods: Record<string, string> = {
  BACKTRACKING: 'Backtracking', BACKTRACKING_TABU: 'Backtracking + Tabu Search', GENETIC: 'Генетический алгоритм',
};

function CalculationReport({ run }: { run: SolverRun }) {
  const stages = [
    ['Backtracking', run.params.backtracking as { durationMs: number; starts: number; score: { total: number; unplacedCount: number } } | undefined],
    ['Tabu Search', run.params.tabu as { durationMs: number; score: { total: number; unplacedCount: number } } | undefined],
  ] as const;
  if (!stages.every(([, stage]) => stage)) return null;

  return <div className="scheduleWrap">
    <table aria-label="Результаты расчёта">
      <thead><tr><th>Этап</th><th>Время, мс</th><th>Штраф</th><th>Неразмещённых</th></tr></thead>
      <tbody>{stages.map(([label, stage]) => stage && (
        <tr key={label}>
          <td>{label}{'starts' in stage ? ` (${stage.starts} старта)` : ''}</td>
          <td>{stage.durationMs}</td><td>{stage.score.total}</td><td>{stage.score.unplacedCount}</td>
        </tr>
      ))}</tbody>
    </table>
  </div>;
}

type HoursAuditRow = { discipline: string; lessonType: string; planned: number; placed: number };

function HoursAudit({ run }: { run: SolverRun }) {
  const rows = run.params.hoursAudit as HoursAuditRow[] | undefined;
  if (!rows?.length) return null;
  const planned = rows.reduce((total, row) => total + row.planned, 0);
  const placed = rows.reduce((total, row) => total + row.placed, 0);

  return <details>
    <summary>Сверка академических часов · {placed} из {planned} размещено</summary>
    <div className="scheduleWrap"><table>
      <thead><tr><th>Дисциплина</th><th>Вид занятия</th><th>По нагрузке</th><th>В расписании</th></tr></thead>
      <tbody>{rows.map(row => (
        <tr key={JSON.stringify([row.discipline, row.lessonType])}>
          <td>{row.discipline}</td><td>{row.lessonType}</td><td>{row.planned}</td><td>{row.placed}</td>
        </tr>
      ))}</tbody>
    </table></div>
  </details>;
}

function RunConflicts({ db, run }: { db: ServerData; run: SolverRun }) {
  const [entries, setEntries] = useState<ConflictEntry[]>();
  const [error, setError] = useState('');
  const [revision, setRevision] = useState(0);
  const dates = db.catalogs.calendar.map(day => String(day.dayDate)).sort();
  const from = dates[0];
  const to = dates.at(-1);

  useEffect(() => {
    let active = true;
    async function load() {
      if (!from || !to) {
        setEntries([]);
        return;
      }
      const lessons = await http.lessons(run.id, from, to);
      const results: ConflictEntry[] = [];
      for (let offset = 0; active && offset < lessons.length; offset += 8) {
        const batch = await Promise.all(lessons.slice(offset, offset + 8).map(async lesson => ({
          lesson, conflicts: await http.conflicts(lesson.id),
        })));
        results.push(...batch.filter(entry => entry.conflicts.length));
      }
      if (active) setEntries(results);
    }

    void load().catch(failure => {
      if (active) setError((failure as Error).message);
    });
    return () => { active = false; };
  }, [run.id, from, to, revision]);

  if (error) return <div className="panel error" role="alert">
    <p>{error}</p>
    <button onClick={() => { setError(''); setRevision(value => value + 1); }}>Повторить проверку</button>
  </div>;
  if (!entries) return <p role="status">Проверка размещённых занятий…</p>;
  if (!entries.length) return <p>У размещённых занятий конфликтов нет.</p>;
  return <>{entries.map(({ lesson, conflicts }) => <div className="panel" key={lesson.id}>
    <h2>{lesson.lessonDate} · {nameOf(db, 'disciplines', db.loads.find(load => load.id === lesson.workloadId)?.disciplineId ?? null)}</h2>
    <ul>{conflicts.map((conflict, index) => <li key={index} className={conflict.hard ? 'error' : 'muted'}>
      {conflict.message}
    </li>)}</ul>
  </div>)}</>;
}

export default function Runs({ db, run, reload, conflictsOnly, select, open }: {
  db: ServerData;
  run?: SolverRun;
  reload: () => Promise<void>;
  conflictsOnly: boolean;
  select: (id: number) => void;
  open: (id: number) => void;
}) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  async function change(action: () => Promise<unknown>) {
    setBusy(true);
    setError('');
    try {
      await action();
      await reload();
    } catch (failure) {
      setError((failure as Error).message);
    } finally {
      setBusy(false);
    }
  }

  function calculate(action: () => Promise<SolverRun>) {
    void change(async () => select((await action()).id));
  }

  if (conflictsOnly) return <>
    <h1>Конфликты расписания</h1>
    {run ? <>
      <label>Вариант
        <select value={run.id} onChange={event => select(Number(event.target.value))}>
          {db.runs.map(item => <option key={item.id} value={item.id}>Вариант №{item.id}</option>)}
        </select>
      </label>
      <RunConflicts key={run.id} db={db} run={run} />
    </> : <p>Нет доступных вариантов.</p>}
  </>;

  const activeSemester = db.runs.find(item => item.params.source === 'semester_pattern')?.params;
  const semesterDates = db.catalogs.calendar
    .filter(day => day.studyDay && day.periodType === 'SEMESTER')
    .map(day => String(day.dayDate))
    .filter(date => (typeof activeSemester?.from !== 'string' || date >= activeSemester.from)
      && (typeof activeSemester?.to !== 'string' || date <= activeSemester.to))
    .sort();
  const totalHours = db.loads.reduce((total, load) => total + load.totalHours, 0);

  return <>
    <h1>Запуски расчёта</h1>
    <p>{semesterDates.length
      ? `Учебные даты в календаре: ${semesterDates[0]} — ${semesterDates.at(-1)}.`
      : 'В календаре нет учебных дат семестра.'} Текущая нагрузка: {totalHours} акад. ч.</p>
    <button disabled={busy || !db.loads.length} onClick={() => calculate(http.generate)}>
      Составить новое расписание
    </button>
    {busy && <p role="status">Выполняется запрос…</p>}
    {!db.runs.length && <p>Сохранённых вариантов пока нет.</p>}
    {error && <p className="error" role="alert">{error}</p>}
    {db.runs.map(item => <div className="panel" key={item.id}>
      <h2>Вариант №{item.id} · {item.approved ? 'Утверждён' : isPreparedRun(item) ? 'Подготовлен к расчёту' : statuses[item.status] ?? item.status}</h2>
      <p>{methods[item.method] ?? item.method} · Занятий {item.totalLessons} · Неразмещённых {item.unplacedLessons}</p>
      <CalculationReport run={item} />
      <HoursAudit run={item} />
      <div className="actions">
        {isPreparedRun(item) && <button disabled={busy} onClick={() => calculate(() => http.calculate(item.id))}>
          Рассчитать
        </button>}
        {item.status === 'FINISHED' && <button className="secondary" disabled={busy}
          onClick={() => calculate(() => http.recalculate(item.id))}>
          Пересчитать в новый вариант
        </button>}
        <button onClick={() => open(item.id)}>Открыть</button>
        <button className="secondary" disabled={busy || item.approved || item.status !== 'FINISHED' || item.unplacedLessons > 0}
          title={item.unplacedLessons > 0 ? 'Сначала разместите все занятия варианта' : undefined} onClick={() => {
          if (confirm('Утвердить этот вариант расписания?')) void change(() => http.approve(item.id));
        }}>Утвердить</button>
        <button className="danger" disabled={busy || item.approved} onClick={() => {
          if (confirm('Удалить вариант и его занятия?')) void change(() => http.removeRun(item.id));
        }}>Удалить</button>
      </div>
    </div>)}
  </>;
}
