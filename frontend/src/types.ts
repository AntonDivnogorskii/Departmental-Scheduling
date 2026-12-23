export type Role='planner'|'dispatcher'|'teacher';
export type User={role:Role;name:string;teacherId?:number};
export type Row={id:number;[key:string]:string|number|boolean|null};
export type Load={id:number;disciplineId:number;teacherId:number;lessonTypeId:number;groupIds:number[];totalHours:number;hoursPerLesson:number;requiredRoomTypeId:number|null};
export type Lesson={id:number;workloadId:number;lessonDate:string|null;timeSlotId:number|null;roomId:number|null;isFixed:boolean;seqNumber:number};
export type Run={id:number;method:string;status:string;isApproved:boolean;totalPenalty:number|null;lessons:Lesson[]};
export type DB={catalogs:Record<string,Row[]>;loads:Load[];runs:Run[]};

export const roles:Record<Role,string>={planner:'Планировщик',dispatcher:'Диспетчер',teacher:'Преподаватель'};
export const nameOf=(db:Pick<DB, 'catalogs'>,key:string,id:number|null)=>{const r=db.catalogs[key]?.find(x=>x.id===id);return String(r?.name??r?.fullName??r?.number??'—')};
