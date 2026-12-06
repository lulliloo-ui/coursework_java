# Агрегатор данных из REST API

Курсовая работа, этап 1: консольное Java-приложение, которое опрашивает три открытых REST API, приводит ответы к единой модели, сохраняет их в файл (JSON или CSV) и умеет читать этот файл обратно.

## Выбранные API

Все три API открытые, ключ не нужен, ответ в JSON с вложенными объектами или массивами, принимают параметры.

| API | Что даёт | Параметр запроса | Адрес |
|---|---|---|---|
| Deezer | поиск музыкальных треков | текст поиска (`eminem`), `limit` | `https://api.deezer.com/search?q=...&limit=...` |
| TVmaze | поиск сериалов | название (`breaking bad`) | `https://api.tvmaze.com/search/shows?q=...` |
| Nager.Date | государственные праздники страны | код страны (`RU`, `US`), год берётся текущий | `https://date.nager.at/api/v3/PublicHolidays/{год}/{страна}` |

### Что получаем и что сохраняем

#### 1. Deezer

Ответ API (сокращённо): список треков в поле `data`, у каждого трека вложенные объекты `artist` и `album`.

```json
{
  "data": [
    {
      "id": 916424,
      "title": "Without Me",
      "link": "https://www.deezer.com/track/916424",
      "duration": 290,
      "rank": 961431,
      "artist": { "id": 13, "name": "Eminem" },
      "album": { "id": 103248, "title": "The Eminem Show", "cover": "https://api.deezer.com/album/103248/image" }
    }
  ]
}
```

Сохраняется (одна запись на трек):

```json
{
  "source": "Deezer",
  "category": "music",
  "query": "eminem",
  "timestamp": "2026-11-18T16:00:00Z",
  "fields": {
    "title": "Without Me",
    "url": "https://www.deezer.com/track/916424",
    "rank": 961431,
    "duration": 290,
    "artist": "Eminem",
    "album": { "id": 103248, "title": "The Eminem Show", "cover_url": "https://api.deezer.com/album/103248/image" }
  }
}
```

Поле `preview` не сохраняется: в этой ссылке временная подпись, которая меняется при каждом запросе.

#### 2. TVmaze

Ответ API (сокращённо): список, в каждом элементе объект `show` с вложенными `rating`, `image` и массивом `genres`.

```json
[
  {
    "score": 1.18,
    "show": {
      "name": "Breaking Bad",
      "url": "https://www.tvmaze.com/shows/169/breaking-bad",
      "genres": ["Drama", "Crime", "Thriller"],
      "premiered": "2008-01-20",
      "rating": { "average": 9.2 },
      "image": { "medium": "https://static.tvmaze.com/uploads/images/medium_portrait/501/1253519.jpg" }
    }
  }
]
```

Сохраняется:

```json
{
  "source": "TVmaze",
  "category": "tv-show",
  "query": "breaking bad",
  "timestamp": "2026-11-18T15:30:00Z",
  "fields": {
    "title": "Breaking Bad",
    "url": "https://www.tvmaze.com/shows/169/breaking-bad",
    "premiered": "2008-01-20",
    "rating": 9.2,
    "genres": ["Drama", "Crime", "Thriller"],
    "image_url": "https://static.tvmaze.com/uploads/images/medium_portrait/501/1253519.jpg"
  }
}
```

Если у сериала нет оценки, в `rating` записывается `null`.

#### 3. Nager.Date

Ответ API: сразу список праздников.

```json
[
  {
    "date": "2026-01-01",
    "localName": "Новый год",
    "name": "New Year's Day",
    "countryCode": "RU",
    "global": true,
    "counties": null,
    "types": ["Public"]
  }
]
```

Сохраняется:

```json
{
  "source": "Nager.Date",
  "category": "holiday",
  "query": "RU",
  "timestamp": "2026-11-18T15:45:00Z",
  "fields": {
    "localName": "Новый год",
    "name": "New Year's Day",
    "date": "2026-01-01",
    "countryCode": "RU",
    "types": ["Public"]
  }
}
```

## Единая модель

Все ответы превращаются в одну запись `MediaRecord`:

| Поле | Значение |
|---|---|
| `source` | название API (`Deezer`, `TVmaze`, `Nager.Date`) |
| `category` | вид данных (`music`, `tv-show`, `holiday`) |
| `query` | параметр, с которым делали запрос |
| `timestamp` | когда данные получены |
| `fields` | данные записи в виде «ключ: значение» (у каждого API свой набор ключей) |

Общая оболочка одинакова у всех источников, поэтому новый API не требует менять модель.

## Архитектура

```
org.example
├── model     MediaRecord (единая модель), DataFormat (JSON / CSV)
├── http      ApiHttpClient: единственное место, где выполняются HTTP-запросы
├── source    DataSource (интерфейс) и его реализации: DeezerSource, TvmazeSource, NagerDateSource
├── storage   DataStorage (интерфейс), JsonDataStorage, CsvDataStorage
├── service   Aggregator: находит нужный источник и запрашивает у него данные
├── cli       CommandParser, Command, CommandLineApp: работа с консолью
├── config    AppConfig: значения по умолчанию
├── util      JsonUtils: безопасное чтение значений из JSON
└── app       AppFactory: единственное место, где создаются и связываются все объекты
```

Как это работает:

```
Main
 ├─ CommandParser разбирает аргументы → Command
 ├─ AppFactory собирает все объекты → CommandLineApp
 └─ CommandLineApp.execute(command)
       ├─ Aggregator.poll(...) → нужный DataSource → ApiHttpClient → JSON → список MediaRecord
       └─ DataStorage.save(...) → файл (json или csv)
```

Принципы:

- **Новый API** добавляется новым классом, который реализует `DataSource`, плюс одной строкой в `AppFactory`. Остальной код не меняется.
- **Ядро не зависит от консоли.** Импорты из пакета `cli` есть только внутри самого `cli`.
- **HTTP-запросы** выполняет только `ApiHttpClient`. Консольный код запросов не делает.
- **Зависимости** передаются через конструкторы, сборка объектов вынесена в `AppFactory`.
- Для источников и хранилищ есть собственные исключения (`DataSourceException`, `StorageException`).
## Формат файлов

**JSON**: массив записей (как в примерах выше), с отступами.

**CSV**: колонки `source, category, query, timestamp, fields`. Колонка `fields` содержит JSON-строку, потому что набор полей у разных API разный.

```
source,category,query,timestamp,fields
Deezer,music,eminem,2026-11-18T16:00:00Z,"{""title"":""Without Me"",""rank"":961431}"
```

По умолчанию данные пишутся в `data.json` или `data.csv` (по выбранному формату) в папке запуска.

## Требования

- Java 21 или новее
- Maven 3.9+
- Доступ в интернет

Используемые библиотеки (подключаются через Maven): Jackson (`jackson-databind`, `jackson-datatype-jsr310`), Apache Commons CSV, Logback.

## Сборка

```
mvn clean package
```

## Запуск

Приложение запускается с командой `poll` (опросить API и сохранить) или `print` (вывести файл на экран).

Через Maven:

```
mvn compile exec:java -Dexec.mainClass=org.example.Main -Dexec.args="poll --sources=tvmaze,deezer,nager.date --format=json --mode=create"
```

Или из IntelliJ IDEA: Run → Edit Configurations → у `Main` в поле Program arguments указать аргументы (всё, что идёт после `-Dexec.args=` без кавычек).

### Команда `poll`

| Параметр | Обязательный | Значения | По умолчанию |
|---|---|---|---|
| `--sources=` | да | список через запятую: `tvmaze`, `deezer`, `nager.date` | нет |
| `--format=` | нет | `json` или `csv` | `json` |
| `--mode=` | нет | `create` (новый файл) или `append` (дописать) | `create` |
| `--limit=` | нет | положительное число записей на запрос | `5` |

Параметры запроса для каждого источника пока заданы по умолчанию: `tvmaze` ищет «breaking bad», `deezer` ищет «eminem», `nager.date` берёт страну `US`.

### Команда `print`

| Параметр | Обязательный | Значения | По умолчанию |
|---|---|---|---|
| `--source=` | нет | показать только записи этого источника | все |
| `--format=` | нет | `json` или `csv` (из какого файла читать) | `json` |

### Примеры

```
poll --sources=tvmaze,deezer,nager.date --format=json --mode=create
poll --sources=deezer --format=csv --mode=append --limit=10
print --format=json
print --format=csv --source=deezer
```

Неизвестный параметр или неверное значение дают понятное сообщение об ошибке.

## Логирование

Каждый опрос пишется в консоль двумя строками, `[START]` и `[END]`. `[END]` пишется и при успехе, и при ошибке.

```
02:20:03.120 INFO  [START] tvmaze query=breaking bad
02:20:03.480 INFO  [END] tvmaze query=breaking bad OK records=5
```
 