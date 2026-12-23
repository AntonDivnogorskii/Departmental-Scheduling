import { useState } from 'react';
import { nameOf } from '../types';
import { http, type Resource, type ServerData } from '../api/http';
import type { Row } from '../types';

const labels: Record<Resource, string> = {
  teachers: 'Преподаватели', disciplines: 'Дисциплины', groups: 'Учебные группы',
  rooms: 'Аудитории', buildings: 'Корпуса', equipment: 'Оборудование',
  'lesson-types': 'Виды занятий', 'room-types': 'Типы аудиторий',
  calendar: 'Календарь', 'time-slots': 'Сетка пар',
  'teacher-unavailabilities': 'Недоступность преподавателей',
  'room-unavailabilities': 'Недоступность аудиторий',
};

type Field = {
  key: string;
  title: string;
  options?: string[];
  source?: Resource;
  type?: 'date' | 'time' | 'number' | 'checkbox';
  optional?: boolean;
};

const name = { key: 'name', title: 'Название' };
const date = { key: 'dayDate', title: 'Дата', type: 'date' } as const;
const unavailablePeriod: Field[] = [
  { ...date, optional: true },
  { key: 'timeSlotId', title: 'Пара', source: 'time-slots', optional: true },
  { key: 'reason', title: 'Причина', optional: true },
];
const fields: Record<Resource, Field[]> = {
  buildings: [name],
  disciplines: [name],
  'lesson-types': [name],
  'room-types': [name],
  teachers: [{ key: 'fullName', title: 'ФИО' }],
  groups: [
    name,
    { key: 'size', title: 'Численность', type: 'number' },
    { key: 'studyForm', title: 'Форма обучения', options: ['FULL_TIME', 'PART_TIME'] },
  ],
  rooms: [
    { key: 'number', title: 'Номер' },
    { key: 'buildingId', title: 'Корпус', source: 'buildings' },
    { key: 'roomTypeId', title: 'Тип аудитории', source: 'room-types' },
    { key: 'capacity', title: 'Вместимость', type: 'number' },
  ],
  equipment: [
    name,
    { key: 'portable', title: 'Переносное', type: 'checkbox' },
    { key: 'totalQuantity', title: 'Общее количество', type: 'number', optional: true },
  ],
  calendar: [
    date,
    { key: 'studyDay', title: 'Учебный день', type: 'checkbox' },
    { key: 'weekType', title: 'Чётность недели', options: ['ODD', 'EVEN'] },
    { key: 'periodType', title: 'Период', options: ['SEMESTER', 'SESSION'] },
    { key: 'nonStudyReason', title: 'Причина неучебного дня', options: ['WEEKEND', 'HOLIDAY', 'VACATION', 'OTHER'], optional: true },
    { key: 'worksAsDay', title: 'Соответствует дню недели (1–5)', type: 'number', optional: true },
    { key: 'note', title: 'Примечание', optional: true },
  ],
  'time-slots': [
    { key: 'dayOfWeek', title: 'День недели (1–6)', type: 'number' },
    { key: 'pairNumber', title: 'Номер пары', type: 'number' },
    { key: 'startTime', title: 'Начало', type: 'time' },
    { key: 'endTime', title: 'Окончание', type: 'time' },
  ],
  'teacher-unavailabilities': [
    { key: 'teacherId', title: 'Преподаватель', source: 'teachers' }, ...unavailablePeriod,
  ],
  'room-unavailabilities': [
    { key: 'roomId', title: 'Аудитория', source: 'rooms' }, ...unavailablePeriod,
  ],
};
const values: Record<string, string> = {
  FULL_TIME: 'Очная', PART_TIME: 'Заочная', ODD: 'Нечётная', EVEN: 'Чётная',
  SEMESTER: 'Семестр', SESSION: 'Сессия', WEEKEND: 'Выходной', HOLIDAY: 'Праздник',
  VACATION: 'Каникулы', OTHER: 'Другое',
};

function display(db: ServerData, field: Field, value: Row[string]) {
  if (value === null || value === undefined || value === '') return '—';
  if (field.source === 'time-slots') {
    const slot = db.catalogs['time-slots'].find(item => item.id === value);
    return slot ? `День ${slot.dayOfWeek}, пара ${slot.pairNumber} · ${slot.startTime}` : '—';
  }
  if (field.source) return nameOf(db, field.source, Number(value));
  if (typeof value === 'boolean') return value ? 'Да' : 'Нет';
  return field.options ? values[String(value)] ?? value : value;
}

export default function Catalogs({ db, reload, page, editable }: {
  db: ServerData;
  reload: () => Promise<void>;
  page: string;
  editable: boolean;
}) {
  const keys = (Object.keys(labels) as Resource[]).filter(key => {
    const calendar = key === 'calendar' || key === 'time-slots';
    const availability = key.endsWith('-unavailabilities');
    return page === 'Календарь' ? calendar : page === 'Ограничения' ? availability : !calendar && !availability;
  });
  const [resource, setResource] = useState(keys[0]);
  const [edit, setEdit] = useState<{ draft: Row; original: Row | null } | null>(null);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const columns = fields[resource];

  function open(original: Row | null) {
    setError('');
    const draft: Row = original ? { ...original } : { id: 0 };
    if (!original) {
      for (const field of columns) {
        draft[field.key] = field.type === 'checkbox' ? field.key === 'studyDay'
          : field.optional ? null : field.options?.[0] ?? null;
      }
    }
    setEdit({ original, draft });
  }

  async function save(draft: Row, original: Row | null) {
    setBusy(true);
    setError('');
    try {
      await http.saveCatalog(resource, draft, original);
      setEdit(null);
      await reload();
    } catch (failure) {
      setError((failure as Error).message);
    } finally {
      setBusy(false);
    }
  }

  return <>
    <h1>{page}</h1>
    <div className="toolbar">
      <select aria-label="Раздел" value={resource} onChange={event => setResource(event.target.value as Resource)}>
        {keys.map(key => <option key={key} value={key}>{labels[key]}</option>)}
      </select>
      {editable && <button disabled={busy} onClick={() => open(null)}>Добавить</button>}
    </div>
    {!db.catalogs[resource].length && <p>Записей пока нет.</p>}
    <div className="scheduleWrap"><table>
      <thead><tr>{columns.map(field => <th key={field.key}>{field.title}</th>)}{editable && <th />}</tr></thead>
      <tbody>{db.catalogs[resource].map(row => <tr key={row.id}>
        {columns.map(field => <td key={field.key}>{display(db, field, row[field.key])}</td>)}
        {editable && <td><button className="secondary" disabled={busy} onClick={() => open(row)}>Изменить</button></td>}
      </tr>)}</tbody>
    </table></div>
    {edit && <div className="overlay">
      <form className="modal" onSubmit={event => {
        event.preventDefault();
        void save(edit.draft, edit.original);
      }}>
        <h2>{labels[resource]}</h2>
        {columns.map(field => {
          const value = edit.draft[field.key];
          const update = (next: Row[string]) => {
            const draft = { ...edit.draft, [field.key]: next };
            if (field.key === 'studyDay') {
              if (next) draft.nonStudyReason = null;
              else draft.worksAsDay = null;
            }
            if (field.key === 'portable' && !next) draft.totalQuantity = null;
            setEdit({ ...edit, draft });
          };
          const required = !field.optional || (field.key === 'nonStudyReason' && !edit.draft.studyDay)
            || (field.key === 'totalQuantity' && Boolean(edit.draft.portable));
          const disabled = busy || (resource === 'calendar' && field.key === 'dayDate' && Boolean(edit.original))
            || (field.key === 'nonStudyReason' && Boolean(edit.draft.studyDay))
            || (field.key === 'worksAsDay' && !edit.draft.studyDay)
            || (field.key === 'totalQuantity' && !edit.draft.portable);

          return <label key={field.key}>{field.title}
            {field.source ? <select required={required} disabled={disabled} value={String(value ?? '')}
              onChange={event => update(Number(event.target.value) || null)}>
              <option value="">{required ? 'Выберите' : '—'}</option>
              {db.catalogs[field.source].map(row => <option key={row.id} value={row.id}>{display(db, field, row.id)}</option>)}
            </select> : field.options ? <select required={required} disabled={disabled} value={String(value ?? '')}
              onChange={event => update(event.target.value || null)}>
              <option value="">—</option>
              {field.options.map(option => <option key={option} value={option}>{values[option]}</option>)}
            </select> : field.type === 'checkbox' ? <input type="checkbox" disabled={disabled} checked={Boolean(value)}
              onChange={event => update(event.target.checked)} />
            : <input type={field.type ?? 'text'} required={required} disabled={disabled}
              min={field.type === 'number' ? 1 : undefined} step={field.type === 'time' ? 1 : undefined}
              value={String(value ?? '')}
              onChange={event => update(event.target.value === '' ? null
                : field.type === 'number' ? Number(event.target.value) : event.target.value)} />}
          </label>;
        })}
        {error && <p className="error" role="alert">{error}</p>}
        <button disabled={busy}>Сохранить</button>
        <button type="button" className="secondary" disabled={busy} onClick={() => setEdit(null)}>Отмена</button>
      </form>
    </div>}
  </>;
}
