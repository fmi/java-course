# Audio Stem Batch Processor | Паралелен DJ аудио конвейер 🎚️🎧

Осми декември тъкмо мина. След изтрезняването си от едно домашно в неназовано общежитие в Студентски град Кънчо е открил новата си страст - да диджейства. За съжаление, за целта не е достатъчно само доброто желание, трябва и техника. Специализираните програми за аудиообработка обаче излизат доста извън студентския бюджет на Кънчо, затова той се е захванал с нелеката задача сам да си напише нужния софтуер.

Кодът, който реже една песен на аудио стемове, вече е написан — това е бавна, тежка сметка, използваща [преобразование на Фурие](https://en.wikipedia.org/wiki/Fast_Fourier_transform). Проблемът обаче е друг: песните са много, рязането на всяка отнема време, а лаптопът има няколко ядра, които в момента скучаят. Докато обработваме една песен последователно, останалите чакат на опашка ненужно.

Задачата ви тази седмица е да организирате **едновременната** обработка на всички песни в папката — да разпределите песните между няколко работни нишки, да ги пуснете да работят паралелно и да съберете резултата коректно, без да изгубите или объркате нищо. Самата аудиообработка вече е реализирана и няма да бъде предмет на задачата. Интересува ви междунишковата комуникация.

![Producer-Consumer Pattern](./resources/producer-consumer.png)

- Няколко Producer нишки зареждат песни и ги слагат в обща опашка.
- Consumer нишките ни ще са фиксиран брой (можете да експериментирате, но една добра отправна точка е [`Runtime.getRuntime().availableProcessors()`](https://docs.oracle.com/en/java/javase/27/docs/api//java.base/java/lang/Runtime.html#availableProcessors())) и задачата им ще бъде:
  - да вземат песни от опашката
  - да ги разделят на стемове
  - да запишат резултата

Всички нишки записват резултатите си в общ обект от тип `SeparationReport` (кои песни са успели, кои не).

## Какво ви е дадено

Класът `SpectralStemEngine` е **готов** — не го променяйте. Ако ви е интересно, можете да разгледате кода за обработване на звука в него.

### StemEngine

Извършва същинската аудиообработка. 

```java
package bg.sofia.uni.fmi.mjt.stems.engine;

public interface StemEngine {

    /**
     * Loads and decodes one audio file into memory. This is the producer-side work.
     *
     */
    RawTrack load(Path track);

    /**
     * Splits an already-loaded track into frequency-band stems and writes one WAV file per band
     * into outputDir. This is the consumer-side work.
     *
     * @return the paths of the stem files that were written
     */
    List<Path> separate(RawTrack track, Path outputDir);
}
```

### RawTrack, SeparationReport

```java
public record RawTrack(String name, Path source, int sampleRate, float[] samples) { }
```

`SeparationReport` е резултатът от цялата партида.
Всяка входна песен е или `separated` (с пътищата на създадените стемове), или `failed` (с причината, поради която не е успяла).

```java
package bg.sofia.uni.fmi.mjt.stems;

public record SeparationReport(Map<Path, List<Path>> separated, Map<Path, String> failed) {

    public int successCount();
    public int failureCount();
    public int total();
}
```

## Какво трябва да имплементирате

### BoundedQueue&lt;E&gt;

В пакета `bg.sofia.uni.fmi.mjt.stems.concurrent` имплементирайте BoundedQueue<E>, - thread safe, блокираща опашка от тип FIFO. Реализирайте я **само** със `synchronized` и `wait` / `notify` / `notifyAll`.

```java
package bg.sofia.uni.fmi.mjt.stems.concurrent;

public class BoundedQueue<E> {

    /**
     * @throws IllegalArgumentException if capacity is not positive
     */
    public BoundedQueue(int capacity);

    /**
     * Inserts an element at the back of the queue, blocking while the queue is full
     * until space becomes available.
     *
     * @throws IllegalArgumentException if element is null
     * @throws InterruptedException     if the thread is interrupted while waiting
     */
    public void put(E element) throws InterruptedException;

    /**
     * Removes and returns the element at the front of the queue, blocking while the
     * queue is empty until an element becomes available.
     *
     * @throws InterruptedException if the thread is interrupted while waiting
     */
    public E take() throws InterruptedException;

    /**
     * @return the number of elements currently in the queue
     */
    public int size();

    /**
     * @return the maximum number of elements the queue may hold
     */
    public int capacity();
}
```

### StemSeparator

В пакета `bg.sofia.uni.fmi.mjt.stems` създайте класа `StemSeparator`, който имплементира `StemSeparatorAPI`:

```java
package bg.sofia.uni.fmi.mjt.stems;

public interface StemSeparatorAPI {

    /**
     * Separates every track in tracks into stems, using the engine given at construction time.
     * At most `producers` loads and `consumers` separations run at the same time. A failure on
     * one track (while loading or while separating) must never stop the others: the failing
     * track is recorded in the report's failed map and the rest keep going. The call returns
     * only after every track has been processed and all worker threads have finished. The
     * returned report accounts for every input track exactly once.
     *
     * @throws IllegalArgumentException if tracks is null or contains null, or if outputDir is null
     */
    SeparationReport separateAll(List<Path> tracks, Path outputDir);
}
```

Класът има следния публичен конструктор:

```java
/**
 * @param engine        the audio engine the workers call
 * @param producers     the number of producer (loader) threads
 * @param consumers     the number of consumer (separator) threads
 * @param queueCapacity the capacity of the bounded queue between them
 * @throws IllegalArgumentException if engine is null, or if any of producers, consumers
 *                                  or queueCapacity is not positive
 */
public StemSeparator(StemEngine engine, int producers, int consumers, int queueCapacity);
```

Архитектурата, която трябва да реализирате:

1. Създайте **`producers` на брой нишки производители**, които сами разпределят входните песни помежду си. Всеки производител зарежда песните си чрез `engine.load(...)` и слага резултата в опашката.
2. Създайте **`consumers` на брой нишки-консуматори**, които в цикъл вадят от опашката, разделят чрез `engine.separate(...)` и записват резултата в `SeparationReport`.
3. Нишките създавате **ръчно**. Опашката "между" тях е вашият `BoundedQueue`.
4. `separateAll` приключва едва след като всички нишки приключат. Отчетът се актуализира от няколко нишки едновременно, затова достъпът до него трябва да е **синхронизиран**.

Ако при зареждането или разделянето на дадена песен се хвърли изключение, запишете песента в `failed` (с `getMessage()` на изключението) и продължете с останалите.

## Как да слушате резултата (demo)

Можете да използвате следния snippet, за да инициализирате и използвате `StemEngine` в `main` метод при локално тестване

```java
StemEngine engine = new SpectralStemEngine();
StemSeparator separator = new StemSeparator(engine, 2, 4, 4);
SeparationReport report = separator.separateAll(tracks, outputDir);
```

## Тестване

Концентрирайте се върху поведението, а не върху timing-ите:

- **`BoundedQueue`**: FIFO ред; `put` блокира при пълна опашка и се "отпушва" след `take`; `take` блокира при празна опашка и се "отпушва" след `put`. При много производители и консуматори едновременно нито един елемент не се губи и не се дублира.
- **`StemSeparator`**: всяка песен се обработва точно веднъж; грешка по една песен не спира останалите; никога не текат повече от `producers` зареждания или `consumers` разделяния едновременно; обработката приключва (не "увисват" нишки); отчетът е коректен дори при много песни и много нишки.

За тестовете си подайте **фалшив (fake/stub) `StemEngine`**, който не работи с истинската файлова система — така тествате само логиката с нишките. Точно така работи и грейдърът.

## Пакети

Спазвайте точно имената на пакетите, класовете и публичните сигнатури. В противен случай грейдърът няма да може да тества решението ви.

```
src
└── bg.sofia.uni.fmi.mjt.stems
    ├── StemSeparator.java          
    ├── StemSeparatorAPI.java
    ├── SeparationReport.java
    ├── concurrent
    │   └── BoundedQueue.java       
    └── engine
        ├── StemEngine.java
        ├── RawTrack.java
        └── StemException.java
```

## Забележки

- В грейдъра качете директориите `src` и `test`. **Не** качвайте библиотеките от `lib`, нито аудио файловете, с които тествате локално.
- Ако качвате ваши тестове, имената на класовете трябва да завършват на `Test`.
- Използването на неща от пакета [`java.util.concurrent`](https://docs.oracle.com/en/java/javase/27/docs/api/java.base/java/util/concurrent/package-summary.html) като `ExecutorService`, `BlockingQueue`, concurrent колекции, `Lock`, `Semaphore` и т.н., които още не сме учили, **не е разрешено**.
