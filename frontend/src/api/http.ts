import type { Lesson, Load, Role, Row, User } from '../types';

export type EquipmentRequirement = { equipmentId: number; quantity: number; required?: boolean };
export type ServerLoad = Load & { equipment: EquipmentRequirement[] };
export type SolverRun = {
  id: number;
  method: string;
  params: Record<string, unknown>;
  status: string;
  approved: boolean;
  totalPenalty: number | null;
  totalLessons: number;
  unplacedLessons: number;
};
export const isPreparedRun = (run: SolverRun) => run.status === 'RUNNING' && run.params.state === 'prepared';

export type ScheduledLesson = Lesson & { unplacedReason: string | null };
export type Conflict = { type: string; hard: boolean; message: string; otherLessonId: number | null };
export type Move = { lessonDate: string; timeSlotId: number; roomId: number };

export const resources = [
  'teachers', 'disciplines', 'groups', 'rooms', 'buildings', 'equipment',
  'lesson-types', 'room-types', 'calendar', 'time-slots',
  'teacher-unavailabilities', 'room-unavailabilities',
] as const;
export type Resource = typeof resources[number];
export type ServerData = {
  catalogs: Record<Resource, Row[]>;
  loads: ServerLoad[];
  runs: SolverRun[];
};

type CatalogDto = Record<string, unknown> & { id?: number; date?: string };
type LessonDto = Omit<ScheduledLesson, 'isFixed' | 'timeSlotId'> & {
  fixed: boolean;
  timeSlot: { id: number } | null;
};

const baseUrl = (import.meta.env.VITE_API_URL || '/api').replace(/\/$/, '');

const teacherCatalogs = new Set<Resource>(['groups', 'disciplines', 'rooms', 'lesson-types', 'time-slots', 'calendar']);

async function csrfToken() {
  const response = await fetch(baseUrl + '/auth/csrf', { credentials: 'same-origin' });
  if (!response.ok) throw new Error('Не удалось начать сеанс');
  return (await response.json()).token as string;
}

async function request<T>(path: string, method = 'GET', body?: unknown): Promise<T> {
  const hasBody = body !== undefined;
  const csrf: Record<string, string> = method === 'GET' ? {} : { 'X-CSRF-Token': await csrfToken() };
  let response: Response;
  try {
    response = await fetch(baseUrl + path, {
      method, credentials: 'same-origin',
      headers: { Accept: 'application/json', ...csrf, ...(hasBody ? { 'Content-Type': 'application/json' } : {}) },
      body: hasBody ? JSON.stringify(body) : undefined,
    });
  } catch {
    throw new Error('Не удалось подключиться к серверу расписания');
  }

  if (!response.ok) {
    const problem = await response.json().catch(() => null);
    const details = Array.isArray(problem?.details) ? problem.details : [];
    throw new Error([problem?.message ?? `Ошибка API (${response.status})`, ...details].join('. '));
  }
  if (response.status === 204) return undefined as T;
  if (!response.headers.get('content-type')?.includes('json')) {
    throw new Error('Сервер расписания вернул ответ в неожиданном формате');
  }
  return response.json();
}

function lessonFromDto({ fixed, timeSlot, ...lesson }: LessonDto): ScheduledLesson {
  return { ...lesson, isFixed: fixed, timeSlotId: timeSlot?.id ?? null };
}

async function listCatalog(resource: Resource): Promise<Row[]> {
  const rows = await request<CatalogDto[]>(`/${resource}`);
  return rows.map(row => {
    if (resource === 'calendar' && row.date) {
      return { ...row, id: Number(row.date.replaceAll('-', '')), dayDate: row.date };
    }
    return row as Row;
  });
}

export type TeacherAccount = { login: string; fullName: string; teacherId: number };

export const http = {
  teacherAccounts: () => request<TeacherAccount[]>('/teacher-accounts'),
  bindTeacherAccount: (login: string, teacherId: number) =>
    request<void>('/teacher-accounts/' + encodeURIComponent(login), 'PUT', { teacherId }),
  async session(): Promise<User | null> {
    const response = await fetch(baseUrl + '/auth/me', { credentials: 'same-origin' });
    if (response.status === 401) return null;
    if (!response.ok) throw new Error('Не удалось проверить сеанс');
    return response.json();
  },
  login: (login: string, password: string, role: Role) => request<User>('/auth/login', 'POST', { login, password, role }),
  register: (name: string, login: string, password: string, subjects: string) =>
    request<void>('/auth/register', 'POST', { name, login, password, subjects, role: 'teacher' }),
  logout: () => request<void>('/auth/logout', 'POST'),
  async data(role: Role): Promise<ServerData> {
    const personal = role === 'teacher';
    const [catalogs, loads, runs] = await Promise.all([
      Promise.all(resources.map(async resource => [resource, personal && !teacherCatalogs.has(resource) ? [] : await listCatalog(resource)] as const)),
      request<ServerLoad[]>(personal ? '/auth/workloads' : '/workloads'),
      request<SolverRun[]>(role !== 'planner' ? '/auth/runs' : '/solver-runs'),
    ]);
    return { catalogs: Object.fromEntries(catalogs) as ServerData['catalogs'], loads, runs };
  },

  async saveCatalog(resource: Resource, draft: Row, original: Row | null) {
    const { id, dayDate, ...fields } = draft;
    const body = resource === 'calendar'
      ? { ...fields, date: dayDate }
      : { ...fields, ...(dayDate !== undefined ? { dayDate } : {}) };
    const key = resource === 'calendar' ? original?.dayDate : original?.id;
    const path = key === undefined ? `/${resource}` : `/${resource}/${encodeURIComponent(String(key))}`;
    await request(path, original ? 'PUT' : 'POST', body);
  },

  async saveLoad({ id, ...body }: ServerLoad) {
    await request(id ? `/workloads/${id}` : '/workloads', id ? 'PUT' : 'POST', body);
  },
  removeLoad: (id: number) => request<void>(`/workloads/${id}`, 'DELETE'),

  async lessons(runId: number, from: string, to: string, filter?: { key: string; id: number }) {
    const params = new URLSearchParams({ runId: String(runId), from, to });
    if (filter) params.set(filter.key, String(filter.id));
    return (await request<LessonDto[]>(`/lessons?${params}`)).map(lessonFromDto);
  },
  async myLessons(from: string, to: string) {
    const params = new URLSearchParams({ from, to });
    return (await request<LessonDto[]>('/auth/lessons?' + params)).map(lessonFromDto);
  },
  async unplaced(runId: number) {
    return (await request<LessonDto[]>(`/lessons/unplaced?runId=${runId}`)).map(lessonFromDto);
  },
  conflicts: (id: number) => request<Conflict[]>(`/lessons/${id}/conflicts`),
  checkMove: (id: number, move: Move) => request<Conflict[]>(`/lessons/${id}/check-move`, 'POST', move),
  move: (id: number, move: Move) => request<LessonDto>(`/lessons/${id}/move`, 'PATCH', move),
  action: (id: number, action: 'fix' | 'unfix' | 'unplace') =>
    request<LessonDto>(`/lessons/${id}/${action}`, 'POST'),
  generate: () => request<SolverRun>('/solver-runs/generate', 'POST'),
  calculate: (id: number) => request<SolverRun>(`/solver-runs/${id}/calculate`, 'POST'),
  recalculate: (id: number) => request<SolverRun>(`/solver-runs/${id}/recalculate`, 'POST'),
  approve: (id: number) => request<SolverRun>(`/solver-runs/${id}/approve`, 'POST'),
  removeRun: (id: number) => request<void>(`/solver-runs/${id}`, 'DELETE'),
};
