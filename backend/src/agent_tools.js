/**
 * Tools Досым can actually invoke, as Gemini functionDeclarations.
 *
 * Two kinds:
 *  - server tools run here (Calendar, Gmail) and their result is fed back to the
 *    model so it can talk about what happened;
 *  - client tools are returned to the Android app to run, because the data lives
 *    on the device (reminders are in Room, alarms are in AlarmManager — the
 *    backend cannot create them).
 */

export const CLIENT_TOOLS = new Set(['create_reminder', 'list_reminders', 'cancel_reminder']);

export const toolDeclarations = [
  {
    name: 'create_reminder',
    description:
      'Создать напоминание на устройстве пользователя. Используй, когда пользователь просит ' +
      'о чём-то напомнить, не забыть что-то сделать, или назначает себе задачу со временем.',
    parameters: {
      type: 'object',
      properties: {
        title: {
          type: 'string',
          description: 'Короткая суть напоминания в повелительном наклонении, например "Оплатить аренду".',
        },
        datetime: {
          type: 'string',
          description:
            'Момент срабатывания в ISO 8601 со смещением, например 2026-07-18T09:00:00+05:00. ' +
            'Если пользователь не назвал время — не выдумывай, оставь пустым и переспроси.',
        },
        recurrence: {
          type: 'string',
          enum: ['none', 'daily', 'weekly', 'monthly'],
          description: 'Повтор. По умолчанию none.',
        },
      },
      required: ['title'],
    },
  },
  {
    name: 'list_reminders',
    description:
      'Показать текущие напоминания пользователя. Используй, когда спрашивают "что у меня на сегодня", ' +
      '"какие у меня дела", "что я забыл" и подобное.',
    parameters: {
      type: 'object',
      properties: {
        when: {
          type: 'string',
          enum: ['today', 'tomorrow', 'week', 'all'],
          description: 'Период. По умолчанию all.',
        },
      },
    },
  },
  {
    name: 'cancel_reminder',
    description: 'Удалить напоминание по его названию, когда пользователь просит отменить или убрать его.',
    parameters: {
      type: 'object',
      properties: {
        title: { type: 'string', description: 'Название удаляемого напоминания.' },
      },
      required: ['title'],
    },
  },
  {
    name: 'create_calendar_event',
    description:
      'Создать событие в Google Календаре пользователя. Используй для встреч, приёмов у врача, ' +
      'занятий — того, что занимает промежуток времени, а не просто напоминает о себе.',
    parameters: {
      type: 'object',
      properties: {
        title: { type: 'string', description: 'Название события.' },
        start: { type: 'string', description: 'Начало, ISO 8601 со смещением.' },
        durationMinutes: { type: 'number', description: 'Длительность в минутах. По умолчанию 60.' },
        location: { type: 'string', description: 'Место, если названо.' },
      },
      required: ['title', 'start'],
    },
  },
  {
    name: 'get_upcoming_events',
    description: 'Посмотреть ближайшие события в Google Календаре пользователя.',
    parameters: {
      type: 'object',
      properties: {
        days: { type: 'number', description: 'На сколько дней вперёд смотреть. По умолчанию 7.' },
      },
    },
  },
  {
    name: 'summarize_inbox',
    description:
      'Кратко пересказать свежие письма в Gmail пользователя. Используй на вопросы вроде ' +
      '"что там в почте", "есть что-то важное".',
    parameters: { type: 'object', properties: {} },
  },
  {
    name: 'draft_letter',
    description:
      'Составить официальное письмо: заявление, жалобу, претензию. Используй, когда просят ' +
      'написать документ в организацию.',
    parameters: {
      type: 'object',
      properties: {
        kind: { type: 'string', description: 'Вид письма: жалоба, заявление, претензия.' },
        details: { type: 'string', description: 'Суть ситуации своими словами.' },
      },
      required: ['kind', 'details'],
    },
  },
];
