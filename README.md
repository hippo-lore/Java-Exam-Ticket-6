# Екзаменаційний білет №6 — облік успішності студентів

Навчальний проєкт з дисципліни «Програмування на мові Java». Програма обліковує оцінки десяти студентів, обчислює середній бал і показники успішності групи та надає графічний інтерфейс українською мовою.

## Лінійна форма математичних виразів у Java

У Java вирази записують в один рядок, використовуючи арифметичні оператори `+`, `-`, `*`, `/` і дужки для визначення порядку обчислень. Множення та ділення виконуються раніше за додавання і віднімання; вирази в дужках обчислюються першими. Для ділення цілих чисел Java відкидає дробову частину, тому для точного середнього бала використовується число з десятковою частиною, наприклад `3.0`.

```java
int total = 80 + 90 + 70;
double average = total / 3.0;            // 80.0
double result = (12 + 8) * 3 - 10 / 2.0; // 55.0
```

## Предметна область

- `model.Student` зберігає ПІБ та оцінки з математики, англійської мови й програмування. Метод `calculateAverageGrade()` повертає середній бал за три предмети.
- `model.Group` містить назву групи, спеціальність, факультет, студентів і старосту. `calculateSuccessRate()` повертає відсоток студентів, які мають щонайменше 60 балів з кожного предмета; `countGoodAndExcellentStudents()` рахує тих, у кого всі оцінки в межах 74–100.
- `model.Leader` зберігає ПІБ старости.
- `service.StudentFileService` читає та записує студентів у UTF-8 текстовий файл `students.txt`. Один рядок має формат `ПІБ;математика;англійська;програмування`.
- `Main` запускає Swing-вікно з таблицею, обчисленням успішності та кнопками збереження й завантаження.

Кожна модель має конструктор без параметрів і конструктор із параметрами. Оцінки обмежені діапазоном 0–100. Початковий список містить десять студентів із вигаданими українськими ПІБ і різними оцінками.

## Структура проєкту

```text
src/main/java/
├── Main.java
├── model/
│   ├── Group.java
│   ├── Leader.java
│   └── Student.java
├── service/
│   └── StudentFileService.java
src/test/java/
└── ProjectSmokeTest.java
```

## Збірка та запуск

Потрібен JDK 17 або новіший. Сторонні бібліотеки не використовуються.

```bash
mkdir -p out
javac -encoding UTF-8 -d out src/main/java/model/*.java src/main/java/service/*.java src/main/java/Main.java
java -cp out Main
```

Кнопки збереження та завантаження використовують `students.txt` у поточному каталозі запуску. Помилки читання або запису показуються у вікні повідомлення.

Перевірити обчислення та збереження/завантаження можна окремо:

```bash
javac -encoding UTF-8 -cp out -d out src/test/java/ProjectSmokeTest.java
java -cp out ProjectSmokeTest
```

## Вебверсія

Вебінтерфейс працює на вбудованому `HttpServer` із Java 17; Swing-застосунок і його класи залишаються доступними. Вебверсія надає редагування оцінок, середній бал, відсоток успішності, кількість хорошистів і відмінників, а також збереження, завантаження та імпорт файлу `students.txt`.

Запустити локально:

```bash
mkdir -p out
javac --add-modules jdk.httpserver -encoding UTF-8 -d out \
  src/main/java/model/*.java src/main/java/service/*.java \
  src/main/java/Main.java src/main/java/WebServer.java
cp -R src/main/resources/. out/
PORT=8080 STUDENTS_FILE=students.txt java --add-modules jdk.httpserver -cp out WebServer
```

Відкрийте <http://localhost:8080>. Файл має формат `ПІБ;математика;англійська;програмування`, кодування UTF-8. Кнопка «Зберегти зміни» записує дані на сервері, «Завантажити збережене» читає їх назад; окремо можна імпортувати текстовий файл із пристрою або завантажити поточні дані. Розмір файлу обмежено 1 МБ.

### Розгортання на Render

1. Створіть Pull Request і злийте зміни до гілки репозиторію, яку плануєте розгортати.
2. У Render виберіть **New → Blueprint**, під'єднайте репозиторій і підтвердьте використання `render.yaml`.
3. Blueprint створить Docker web service зі сховищем для `/var/data`. Змонтований диск зберігає `students.txt` під час перезапусків і повторних розгортань; для нього потрібен платний план Render Starter або вище.
4. Після завершення розгортання відкрийте URL сервісу. Render надає змінну `PORT`; вебсервер слухає `0.0.0.0`, а дані зберігаються у `/var/data/students.txt`.

Для локальної перевірки Docker-образу:

```bash
docker build -t java-exam-ticket-6 .
docker run --rm -p 8080:8080 -v "$PWD/data:/var/data" java-exam-ticket-6
```

### Перевірки

```bash
mkdir -p out
javac --add-modules jdk.httpserver -encoding UTF-8 -d out \
  src/main/java/model/*.java src/main/java/service/*.java \
  src/main/java/Main.java src/main/java/WebServer.java \
  src/test/java/ProjectSmokeTest.java src/test/java/WebServerTest.java
java -cp out ProjectSmokeTest
java --add-modules jdk.httpserver -cp out:src/main/resources WebServerTest
```
