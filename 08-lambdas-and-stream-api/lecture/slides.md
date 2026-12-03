class: center, middle

# Ламбда изрази и Stream API

03.12.2026

.center[![Lambda](images/08.1-lambda.jpeg)]

---

### Миналата събота завършихме с обещание

```java
Files.lines(hugeLog)                 // Stream<String> — но какво е Stream?
     .filter(line -> line.contains("ERROR"))
     .count();                       // ...оставихме този въпрос отворен
```

<br>

<div style="background:#eef3f7; border-left:5px solid #3b6ea5; padding:10px 16px; border-radius:6px;">
🧠 <code>Files.lines()</code> ни върна нещо, наречено <b>Stream</b>, и го обработихме <b>декларативно</b>
— казахме <i>какво</i> искаме (филтрирай, преброй), не <i>как</i> да се обходи файлът. Днес ще разберем как работи това.
</div>

---

### Предната лекция говорихме за:

- Входно-изходни потоци
- Работа с файловата система

---

### Днес ще разгледаме:

- Lambda изрази
- Java Stream API

.center[![Where are we?](images/08.0-where-are-we.png)]

---

class: center, middle

# Част 1 — Ламбдa изрази

---

### Функционални интерфейси

- *Функционалните интерфейси* са интерфейси с точно един абстрактен метод
- Понякога се наричат още *SAM (Single Abstract Method) интерфейси*
- Няма проблем, освен абстрактния си метод, да имат произволен брой статични или `default` методи
- Могат да се анотират с незадължителната анотация `@FunctionalInterface`

---

### Един пример

```java
public class NamesSorter {
    public static void main(String[] args) {
        List<String> names = Arrays.asList("Peter", "Anastasia", "Mike", "Bob");
        Collections.sort(names, new NamesLengthComparator());
        System.out.println(names); // [Bob, Mike, Peter, Anastasia]
    }
}

class NamesLengthComparator implements Comparator<String> {
    @Override
    public int compare(String o1, String o2) {
        return Integer.compare(o1.length(), o2.length());
    }
}

// Налага се да създадем отделен клас, имплементиращ SAM интерфейс
```

---

### Един пример

```java
// Може да го направим и с анонимен вътрешен клас,
// но пак има доста boilerplate код
public class NamesSorter {
    public static void main(String[] args) {
        List<String> names = Arrays.asList("Peter", "Anastasia", "Mike", "Bob");
        Collections.sort(names, new Comparator<String>() {
            @Override
            public int compare(String a, String b) {
                return Integer.compare(a.length(), b.length());
            }
        });
        System.out.println(names); // [Bob, Mike, Peter, Anastasia]
    }
}
// Има ли начин да подадем само дефиниция на функция като аргумент?
```

---

### Един пример

```java
Collections.sort(names, new Comparator<String>() {
    @Override
    public int compare(String a, String b) {
        return Integer.compare(a.length(), b.length());
    }
});

// define just the function
Collections.sort(names, (String a, String b) -> {
    return Integer.compare(a.length(), b.length());
});

// omit {} and return
Collections.sort(names, (String a, String b) -> Integer.compare(a.length(), b.length()));

// infer argument types
Collections.sort(names, (a, b) -> Integer.compare(a.length(), b.length()));
```

---

### Ламбда израз

- Функция без име, която не е метод на клас, се нарича *ламбда функция* или *ламбда израз*.
- Терминът идва от ламбда смятането - формален математически модел за описание на изчисления (алгоритъм), който може да се използва за описание на произволна машина на Тюринг. Въведено е от Алонзо Чърч през 30-те години на 20-ти век.

---

### Ламбда изрази - синтаксис

`parameters -> body`

- Списъкът с параметри се огражда с кръгли скоби, а параметрите се разделят със запетаи. Може да е празен ()
- Типът на параметрите може да бъде
    - експлицитно зададен
    - inferred: с `var` или въобще пропуснат
- Когато има един-единствен параметър и неговият тип може да бъде пропуснат, може да се пропуснат и скобите
- Тялото на ламбда израз се огражда с фигурни скоби {} и може да съдържа нула, един или повече оператори, разделени с ;
    - Когато има единствен израз в тялото, операторът `return` може да бъде пропуснат
    - Когато имаме повече от един израз, трябва изрично да използваме оператор `return`

---

### Ламбда изрази - примери

```java
// one parameter
(String name) -> System.out.println("Hello " + name);

// type inference
(name) -> System.out.println("Hello " + name);

// omit ()
name -> System.out.println("Hello " + name);

// three parameters
(int a, int b, double c) -> a + b + c;

// type inference
(a, b, c) -> a + b + c;

// empty body
() -> {};
```

---

### Ламбда изрази - примери

```java
// omit {} and the return as there is single expression in the body
(a, b) -> a + b;

// multiple expressions in the body
(a, b) -> {a = 5; b = 2; return a + b;};

// body on multiple lines
(a, b) -> {
    a = 5;
    b = 2;
    return a + b;
};
```

---

### Функции със странични ефекти

- *Страничен ефект* е всяко действие във функция, което променя външно за нея състояние:
    - промяна на данни (външни за функцията)
    - I/O операция
    - хвърляне на изключение
    - извикване на друга функция, която предизвиква страничен ефект
- Всеки метод в Java, който е от тип `void`, извършва страничен ефект.

---

### Функции със странични ефекти - пример

```java
public class BankAccount {

    private int balance = 100;

    public int transfer(int amount) {
        balance += amount;
        return balance;
    }

}
```

<br>

```java
BankAccount account = new BankAccount();
account.transfer(10); // 110
account.transfer(10); // 120
```

---

### Чисти функции

- *Чистите функции* нямат странични ефекти
- Винаги когато извикаме функцията с дадени аргументи, е гарантиран един и същ резултат

---

### Чисти функции

- Резултатът им може да се запази и преизползва
- Извикването на функцията може да бъде заменено с резултата (*referential transparency*)
- Чистите функции са лесно композируеми
- Чистите функции улесняват анализа и откриването на проблеми
- Позволяват изчислението да се паралелизира

---

### Чисти функции - пример

```java
public static int add(int a, int b) {
    return a + b;
}
```

<br>

```java
add(3, 5) // 8
add(3, 5) // 8
```

---

### Функции от по-висок ред

- Функции, които приемат като аргумент функция или връщат функция като резултат, се наричат *функции от по-висок ред*
- Функциите от по-висок ред ни предоставят средство, с което да композираме логика, комбинирайки функции

---

### Тип на ламбда израз

- Java e статично типизиран език ⇨ ламбда изразите също си имат тип
- Типът на ламбда израз е *някакъв* функционален интерфейс
- По време на компилация ламбда изразът трябва да съответства на абстрактния метод на функционалния интерфейс
    - следователно се определят типът и на параметрите на функцията, и на връщания резултат
- Може да декларираме променливи от тип функционален интерфейс и да им присвояваме ламбда изрази, или да декларираме методи с формални параметри от функционален интерфейсен тип и да подаваме ламбда израз като аргумент

---

### Стандартни функционални интерфейси

JDK-то съдържа множество стандартни функционални интерфейси. Намират се в пакета `java.util.function`.
Четирите най-използвани от тях са

<br>

| Интерфейс        | Ламбда нотация |
| :--------------- | :------------- |
| `Supplier<T>`    | () -> T        |
| `Consumer<T>`    | (T) -> void    |
| `Predicate<T>`   | (T) -> boolean |
| `Function<T, R>` | (T) -> R       |

---

### `Supplier<T>: () -> T`

Представлява операция без аргументи, която връща резултат.
Съдържа един абстрактен метод, `T get()`.

<br>

```java
Supplier<Integer> supplyYear = () -> 2027;
System.out.println(supplyYear.get()); // 2027
```

---

### `Consumer<T>: (T) -> void`

```java
// Представлява операция, която приема единствен аргумент като вход
// и не връща резултат. За разлика от повечето функционални интерфейси,
// Consumer<T> работи чрез странични ефекти.
// Съдържа един абстрактен метод, `void accept(T t)`.
// Съдържа и метод `default Consumer<T> andThen(Consumer<T> after)`,
// чрез който може да се chain-ва с други `Consumer<T>` операции.

Consumer<Double> inEUR = s -> System.out.println("EUR: " + s);
Consumer<Double> inUSD = s -> System.out.println("USD: " + s);

inEUR.accept(10.0); // EUR: 10.0
inEUR.andThen(inUSD).accept(10.0); // EUR: 10.0
                                   // USD: 10.0
```

---

### `Predicate<T>: (T) -> boolean`

```java
// Представлява предикат: булева функция с един аргумент.

// abstract method: evaluates this predicate on the given argument
boolean test(T t);

// Returns a predicate that represents the logical negation
// of this predicate
default Predicate<T> negate();

// Returns a composed predicate that represents a short-circuiting
// logical AND of this predicate and another
default Predicate<T> and(Predicate<? super T> other);

// Returns a composed predicate that represents a short-circuiting
// logical OR of this predicate and another
default Predicate<T> or(Predicate<? super T> other);

// Returns a predicate that tests if two arguments are equal
// according to Objects.equals(Object, Object)
static <T> Predicate<T> isEqual(Object targetRef);
```

---

### `Predicate<T>: (T) -> boolean`

```java
Predicate<Integer> isLessThan10 = i -> i < 10;
Predicate<Integer> isGreaterThan0 = i -> i > 0;
System.out.println(isLessThan10.and(isGreaterThan0).test(5)); // true
System.out.println(isLessThan10.and(isGreaterThan0).test(10)); // false
```

---

### `Function<T, R>: (T) -> R`

```java
// Представлява функция, която приема един аргумент и връща резултат

// abstract method: applies this function to the given argument
R apply(T t);

// Returns a composed function that first applies this function to its
// input, and then applies the after function to the result
default <V> Function<T,V> andThen(Function<? super R,? extends V> after);

// Returns a composed function that first applies the before function
// to its input, and then applies this function to the result
default <V> Function<V,R> compose(Function<? super V,? extends T> before);

// Returns a function that always returns its input argument
static <T> Function<T,T> identity();
```

---

### `Function<T, R>: (T) -> R`

```java
Function<Integer, Integer> square = i -> i * i;
Function<Integer, Integer> subtractOne = i -> i - 1;
System.out.println(square.andThen(subtractOne).apply(3)); // 8
System.out.println(square.compose(subtractOne).apply(3)); // 4

// z1(x) = f(g(x))
Function<Integer, Integer> z1 = f.compose(g);

// z2(x) = g(f(x))
Function<Integer, Integer> z2 = f.andThen(g);
```

---

### Други стандартни функционални интерфейси

Останалите 39 функционални интерфейси в [`java.util.function`](https://docs.oracle.com/en/java/javase/27/docs/api/java.base/java/util/function/package-summary.html) са вариации на четирите разгледани.
Създадени са, за да се постигне едно или няколко от следните:
- по-добро бързодействие чрез избягване на autoboxing чрез използване на примитивните типове `int`, `long` и `double`
- позволяване на два аргумента и/или по-кратка нотация

  ```java
  // shorter notation without generics and avoiding autoboxing
  IntFunction<R>

  // function of two arguments
  BiFunction<T, U, R>

  // allows two input parameters of type T and returns a value of type T
  BinaryOperator<T>
  ```

---

### Контекст на ламбда израз

- Компилаторът определя типа на ламбда израз в зависимост от контекста на употребата му:
    - инициализация или присвояване на променлива
    - параметър на метод или конструктор
    - връщане на резултат от метод
    - cast операция
- Един и същ ламбда израз може да има различен тип в зависимост от контекста:

  ```java
  Function<String, Integer> func = x -> 1;
  Comparable<Double>        comp = x -> 1;
  ```

---

### Variable capture

- Ламбда изразите могат да достъпват променливи, декларирани извън самия ламбда израз. Това може да са
    - локални променливи
    - член-променливи на обхващащия клас
    - статични член-променливи на обхващащия клас

---

### Variable capture

- Ако ламбда израз използва локална променлива, декларирана извън него, тази променлива трябва да е `final` или *ефективно final* (т.е. да не променя стойността си след инициализацията)
- Причината за това ограничение е, че ламбда функцията може да се предава като аргумент и да се изпълнява в различни контексти (например, различни нишки) и резултатът от изпълнението ѝ не трябва да зависи от контекста
    - Освен това е възможно ламбда изразът да се изпълни след като локалната променлива е унищожена (например, ако метод връща такъв ламбда израз като резултат)

---

### Variable capture

```java
int x = 7;
Function<Integer, Integer> multiply = i -> i * x;
//x++; // would cause compilation error on the line above
       // java: local variables referenced from a lambda expression must be final
       // or effectively final
```

---

### Ключовите думи `this` и `super`

- Ключовата дума `this` в ламбда израз реферира инстанцията на обхващащия клас, която се нарича още *обхващаща инстанция (enclosing instance)*, *обхващащ контекст* или *обхващащ scope*
- Ключовата дума `super` в ламбда израз реферира инстанцията на родителя на обхващащия клас

---

### Ламбда изрази: добри практики

- **Non-interference:** Не променяй данните на източника, върху който работи потокът.
- **Stateless:** Избягвай промяна на външно състояние и зависимост от променливо състояние извън ламбда израза.
- **Keep it simple:** Предпочитай кратки и ясни ламбда изрази. При по-сложна логика използвай отделен метод.

<br>

Това не са просто стилови препоръки. Ще видим, че при паралелни потоци нарушаването на *non-interference* и *stateless* може да доведе до некоректни резултати и недетерминистично поведение.

---

### Референции към методи

Много често в ламбда изразите просто делегираме параметрите на някой съществуващ метод:

```java
Comparator<String> comp1 = (s1, s2) -> s1.compareTo(s2);
```

<br>

Референциите към методи са удобен синтаксис, с който може да се реферира съществуващ метод на клас:

```java
Comparator<String> comp2 = String::compareTo;
Predicate<String> filter = "Коко"::equalsIgnoreCase;
```

---

### Референции към методи - видове

Референция към статичен метод (ClassName::methName)

```java
String::valueOf
```

<br>

Референция към метод на конкретна инстанция от даден клас (instanceRef::methName)

```java
"FPRocks!"::equals
```

<br>

Референция към метод на произволна инстанция на даден клас (ClassName::methName)

```java
String::toLowerCase
```

---

### Референции към методи - видове

Конструктор (ClassName::new)

```java
String::new, String[]::new
```

<br>

Метод на суперкласа (super::methName)

```java
super::equals
```

---

class: center, middle

# Част 2 — Java Stream API

---

### Java Stream API

- Ламбда изразите, заедно с функционалните интерфейси, разширяват възможностите на Java с елементи на функционалното програмиране
- Те позволяват предаването на поведение (функции) като параметри на библиотеки, оптимизирани за бързодействие при обработката на данни
    - По този начин, един app developer може да се фокусира върху бизнес логиката на приложението си, оставяйки аспекти като бързодействието на авторите на въпросните библиотеки.
- Една такава основна библиотека е `java.util.stream`

---

### `java.util.stream`

- Интерфейсите и класовете от пакета [`java.util.stream`](https://docs.oracle.com/en/java/javase/27/docs/api/java.base/java/util/stream/package-summary.html), които съвкупно наричаме Java Stream API, са предназначени за ефективната последователна или паралелна обработка на крайни или безкрайни потоци от данни
- Алгоритмите, работещи с данни във вид на потоци, се реализират като последователност (pipeline) от операции върху елементите на потока

---

### Инициализация на поток (Stream) — обзор

Има различни начини за създаване на поток според източника на данните

| Източник на данните | Основни методи | Пример |
|---|---|---|
| Явно зададени стойности | `Stream.of()`, `Stream.empty()` | `Stream.of(1, 2, 3)` |
| Колекция или масив | `.stream()`, `Arrays.stream()` | `list.stream()` |
| Примитивни стойности | `IntStream`, `LongStream`, `DoubleStream` | `IntStream.range(0, 10)` |
| Файлове и директории | `Files.lines()`, `Files.list()`, `Files.walk()` | `Files.lines(path)` |
| Генерирани стойности | `Stream.iterate()`, `Stream.generate()` | `Stream.iterate(1, n -> n + 1)` |

<br>

<div style="background:#eef3f7; border-left:5px solid #3b6ea5; padding:8px 16px; border-radius:6px;">
🧠 <b>Връзка с Lab 07:</b> Помните ли как обработихме 10 GB файл, без да го зареждаме целия?
Това е една от важните възможности на Stream API, но как се обработват данни, без да се заредят предварително?
</div>

---

### Операции върху потоци

- Много от методите на `Stream` интерфейса - онези, които имат параметър функционален интерфейсен тип, се наричат *операции*
- Stream API-то предоставя набор от функции от по-висок ред, чрез които декларативно можем да обработим данните

---

### Операции върху потоци

- Операциите с потоци биват два вида:
    - *Междинни* – връщат `Stream` обект като резултат
    - *Терминални* – връщат обект, различен от `Stream`, или не връщат резултат

- Обработката на потоци типично се организира като pipeline
    - потокът се създава с инициализираща операция,
    - поредица от междинни операции обработват потока, като резултатът от всяка става вход за следващата във веригата
    - накрая терминална операция продуцира резултат или страничен ефект и приключва потока

---

### Операции върху потоци

.center[![Stream pipeline](images/08.2-stream-operations-pipeline.png)]

```java
// Stream API pipeline
record Employee(String id, String firstName, String lastName, int age, double salary) {}
List<Employee> people;
// [...]
List<Employee> result = people.stream()
        .filter(p -> p.firstName().equals("Nikolay"))
        .filter(p -> p.age() < 25)
        .sorted(Comparator.comparing(Employee::lastName))
        .toList();
```

---

### Междинни операции върху потоци

- Междинните операции връщат `Stream` обект
- който съдържа същите или модифицирани елементи,
- като типът на елементите може да е същият или различен от типа на елементите във входния поток.
- Според функционалността си, се разделят на *филтриращи*, *map-ващи* и *сортиращи*

---

### Филтриращи междинни операции: `filter`

```java
// Междинна операция, приема функция (T -> boolean), т.е. предикат
// и връща поток само с елементите, за които предикатът е true.

employees.filter(e -> e.age() < 25);
```

---

### Филтриращи междинни операции: `limit`

```java
// Междинна операция, приема цяло число N и връща краен поток
// само с първите N елемента на входния поток. Особено често се използва,
// за да се обработи крайна част от безкраен поток.

employees.limit(100);
```

---

### Филтриращи междинни операции: `distinct`

```java
// Междинна операция без аргументи, връща елементите на входния поток
// като премахва повтарящите се. Критерият за еднаквост е equals().

employees.distinct();
```

---

### Филтриращи междинни операции: `skip`, `dropWhile`, `takeWhile`

```java
// Междинна операция, приема цяло число N и връща поток,
// игнорирайки (пропускайки) първите N елемента на входния поток.

employees.skip(10);

// пропуска първите елементи на потока, докато предикатът връща true

employees.dropWhile(e -> e.age() < 18);

// допуска само първите елементи на потока, докато предикатът връща true

employees.takeWhile(e -> e.name().startsWith("A"));
```

---

### Map-ващи междинни операции: `map`

- Map-ващите операции са единствените междинни операции, които променят елементите на входния поток
- Те map-ват, (трансформират) всеки елемент на входния поток към нов елемент
- Map е междинна операция, приема функция (`T -> V`) и връща поток със същия брой елементи, но oт новия тип (`V`)

  ```java
  employees.map(e -> e.name());

  // map операции, специализирани за примитивни потоци -
  // mapToInt, mapToLong, mapToDouble

  employees.mapToInt(e -> e.age());
  employees.mapToDouble(e -> e.salary());

  // the same as the above but with method reference
  employees.mapToDouble(Employee::salary);
  ```

---

### Map-ващи междинни операции: `flatMap`

Междинна операция, приема функция (`T -> Stream[V]`) и връща поток с линейна структура (flat), вместо поток от потоци.

```java
// Returns 1-dimensional stream with all employee bonuses
// Stream<T> -> flatMap -> Stream<V>
employees.flatMap(e -> Stream.of(e.salary(), e.bonus()));
```

<br>

Има и `flatMap` операции, специализирани за примитивни потоци - `flatMapToInt`, `flatMapToLong`, `flatMapToDouble`

---

### Сортиращи междинни операции: `sorted`

```java
// according to their natural order
employees.sorted();

// according to the specified Comparator
employees.sorted(Comparator.comparingDouble(Employee::salary));
```

<br>

Обърнете внимание, че тези операции не могат да приключат, докато не се обработят всички елементи на потока.
Тези операции могат да изискват значителни изчислителни и паметови ресурси, поради което е необходимо да се прецени приложимостта им при обработка на големи потоци.

<div style="background:#fff7e6; border-left:5px solid #d08700; padding:8px 16px; border-radius:6px;">
🪤 <b>Намери бъга:</b> <code>sorted((e1, e2) -> e1.salary() < e2.salary())</code>
</div>

---

### Сортиращи междинни операции: `sorted`

```java
// according to their natural order
employees.sorted();

// according to the specified Comparator
employees.sorted(Comparator.comparingDouble(Employee::salary));
```

<br>

Обърнете внимание, че тези операции не могат да приключат, докато не се обработят всички елементи на потока.
Te са скъпи откъм ресурси и бавни откъм performance, така че трябва да се ползват само за малки потоци.

<div style="background:#fff7e6; border-left:5px solid #d08700; padding:8px 16px; border-radius:6px;">
🪤 <b>Намери бъга:</b> <code>sorted((e1, e2) -> e1.salary() < e2.salary())</code> <br>
Нe се компилира: <code>Comparator.compare</code> връща <code>int</code>, не <code>boolean</code>. Затова използвай
<code>Comparator.comparingDouble(...)</code>.
</div>

---

### Терминални операции: обработка елемент по елемент с `forEach`

Терминална операция, приема функция (`T -> void`) и не връща резултат (т.е. няма функционална природа)

<br>

```java
// Prints the name and age of each employee
// Stream<T> -> forЕach -> void

employees.forEach(e -> System.out.println(e.name() + " " + e.age()));
```

---

### Терминални операции: `reduce`

Терминална операция, приема функция (`(T, T) -> T`) и връща единичен резултат

<br>

```java
// Returns the sum of employee salaries
// Stream<T> -> reduce -> T
employees.mapToDouble(Employee::salary)
     .reduce((res, el) -> res + el);
```

<br>

- Специализирани reduce операции: `min()`, `max()`
- Допълнителни reduce операции за `Int`/`Long`/`DoubleStream`: `sum()`, `average()`

---

### `reduce` - обща форма

`reduce` има и по-обща форма, която позволява да се върне резултат, различен от типа на потока ((V, T) -> V)

```java
// Stream<T> -> reduce -> V
double result = employees.reduce(
    0.0,                               // initial value a.k.a identity (неутрален елемент)
    (res, el) -> res + el.salary(),    // accumulator (V, T → V).
    (left, right) -> left + right);    // combiner (V, V → V)
```

<br>

<div style="background:#eef3f7; border-left:5px solid #3b6ea5; padding:8px 16px; border-radius:6px;">
🧠 Защо са ни нужни три аргумента? При паралелно изпълнение потокът може да бъде разделен на части. Всяка част се обработва независимо, а <i>combiner</i> обединява получените частични резултати.
Важно: За коректна редукция началната стойност трябва да бъде неутрален елемент спрямо операцията, операцията трябва да бъде асоциативна и
accumulator и combiner трябва да бъдат съвместими.
</div>

---

### `collect`

- Възможно е `reduce` операция да върне резултат, който не е единичен обект, а колекция
- `collect` предоставя възможност за акумулиране на резултата в колекция

  ```java
  List<Integer> list = Stream.of(1, 2, 3, 4, 5)
                             .collect(ArrayList::new, // supplier
                                      ArrayList::add, // accumulator
                                      ArrayList::addAll); // combiner
  System.out.println(list); // [1, 2, 3, 4, 5]
  ```

---

### `collect` с колектори

Тъй като `collect` в общия си вид изисква три функции, за улеснение в Stream API-то има клас `Collectors` със статични методи, създаващи "готови" специализирани `Collector` обекти за най-често срещаните случаи: `Collectors.toCollection()`, `Collectors.toList()`, `Collectors.toSet()`, `Collectors.toMap()`

<br>

```java
// Java 8+ (returns modifiable List)
List<Integer> list = Stream.of(1, 2, 3, 4, 5)
                           .collect(Collectors.toList());

// Java 16+ (днес стандартът, returns unmodifiable List)
List<Integer> list = Stream.of(1, 2, 3, 4, 5)
                           .toList();
```

- По контракт `Stream.toList()` е еквивалентен на `Collectors.toUnmodifiableList()`.

---

### Още колектори

Класът `Collectors` също така предоставя полезни помощни функции за `reduce` oперации. Най-използваните са:
  - `groupingBy` – групира (агрегира) елементите по дадена класифицираща функция
  - `joining` – конкатенира елементите на потока в низ

<br>

```java
// The result is from type Map<String, List<Employee>>
employees.collect(Collectors.groupingBy(Employee::department));

// The result is a String containing all employee names
// separated by the specified separator string
employees.map(Employee::name).collect(Collectors.joining(", "));
```

---

class: center, middle

# Част 3 — Последователна и паралелна обработка. Optional

---

### Колко пъти ще се извика `map`-функцията?

```java
List<Integer> result = Stream.of(1, 2, 3, 4, 5, 6, 7, 8)
    .filter(n -> n % 2 == 0)
    .map(n -> n * 10)          // ← колко пъти се вика тази функция?
    .limit(2)
    .toList();
```

**Vote** ✋:
- (а) 8
- (б) 4
- (в) 2

---

### Колко пъти ще се извика `map`-функцията?

```java
List<Integer> result = Stream.of(1, 2, 3, 4, 5, 6, 7, 8)
    .filter(n -> n % 2 == 0)
    .map(n -> n * 10)          // ← колко пъти се вика тази функция?
    .limit(2)
    .toList();
```

<br>

<div style="background:#eef3f7; border-left:5px solid #3b6ea5; padding:8px 16px; border-radius:6px; line-height:1.4;">
  🧠 <b>Отговор: 2 пъти.</b> Извикването на терминалната операция <code>toList()</code> задейства
  изпълнението на целия pipeline. Елементите се обработват <b>един по един</b>, като всеки преминава през
  всички междинни операции, преди да бъде обработен следващият. Следователно <b>не</b> се филтрират първо
  всички елементи, и чак след това да се прилага <code>map()</code> върху резултата. В конкретния пример
  <code>filter()</code> премахва нечетните числа, а <code>map()</code> се прилага върху четните. Когато
  <code>limit(2)</code> получи два елемента, обработката на целия pipeline се прекратява. Затова <code>map()</code> се извиква
  само два пъти. Резултатът е <code>[20, 40]</code>.
</div>

<br>

<a href="stream-pipeline-tracer.html" target="_blank">▶️ Отвори интерактивния Stream Pipeline Tracer</a>

---

### Short-Circuiting операции

Операции, които могат да прекратят обхождането на потока преждевременно. <br>
Особено полезни са при безкрайни потоци.

---

### Short-Circuiting операции

- `findFirst()` – връща първия елемент на потока според encounter order, ако има такъв
- `findAny()` – връща произволен елемент от потока
- `allMatch(T -> boolean)` – дали всички елементи отговарят на дадено условие
- `anyMatch(T -> boolean)` – дали някой елемент отговаря на дадено условие
- `noneMatch(T -> boolean)` - дали никой от елементите не отговаря на дадено условие
- `limit(int n)` – връща `n` елементи (междинна операция)

---

### Други терминални операции: `count`

```java
long count = Stream.of(1, 2, 3, 4, 5).count();
System.out.println(count); // 5

// another way
long count2 = Stream.of(1, 2, 3, 4, 5).collect(Collectors.counting());
System.out.println(count); // 5
```

---

### `java.util.Optional<T>`

- Generic контейнер, който представя стойност, която може да присъства или да липсва.
- Някои операции на Stream API-то връщат `Optional<T>`, когато резултатът може да липсва (напр. `findFirst()`, `findAny()`, `max()`, `min()`).
- Позволява изрично обработване на липсваща стойност, вместо използване на `null`.

```java
// Проверка дали има стойност
boolean isPresent = optionalEmployee.isPresent();

// Изпълнява действието само ако има стойност
optionalEmployee.ifPresent(System.out::println);
```

<br>

🧠 **Защо съществува `Optional`?** Чрез него възможността за липса на резултат се представя изрично в типа на връщаната стойност, вместо да се разчита на неявна уговорка между разработчиците.

---

### `java.util.Optional<T>`

```java
// Returns the container value
// or throws NoSuchElementException
Employee e = optionalEmployee.get();

// Returns default value if the value is not present
optionalEmployee.orElse(Employee.UNKNOWN);

// Throws given exception if the value is not present
optionalEmployee.orElseThrow(NoSuchElementException::new);

int result = Stream.of(1, 2, 3, 4, 5)
                .filter(i -> i > 10)
                .findAny()
                .orElse(-1);
System.out.println(result); // -1
```

---

### Stream vs. Collection

- Потоците не са алтернатива на колекциите
- Колекциите са отговорни за съхранение и достъп до данни

---

### Особености на Stream

- нямат собствено хранилище, а използват източник на данни (колекция, файл и т.н.)
- функционален подход – операциите по принцип не трябва да модифицират източника на данни (*non-interference*)
- колекциите винаги имат краен брой елементи, докато Stream може да бъде безкраен
- елементите могат да се "консумират" само веднъж, подобно на итератор
- междинните операции се изпълняват lazily
- позволяват паралелно изпълнение на операциите

---

### Изпълнение на stream pipeline

- Изпълнението може да бъде последователно или паралелно
- Може да превръщате
    - последователен поток в паралелен: чрез методa `parallel()`
    - паралелен поток в последователен: чрез методa `sequential()`
- Междинните операции се изпълняват *lazily*
- Терминалните операции се изпълняват *eagerly*: задействат изпълнението на pipeline-а

---

### Изпълнение на stream pipeline

При безкрайни потоци:

- Терминалните операции, изискващи обработка на целия поток (`toList()`, `count()`, `sorted()`), не завършват.
- Някои stateful операции, като `distinct()` и `sorted()`, могат да изискват съхраняване на голяма част или на всички обработени елементи. При безкрайни потоци това може да доведе до неограничено нарастване на използваната памет или до невъзможност обработката да завърши.
- `limit(n)` позволява ограничаване на обработката до краен брой елементи.

---

### Stateless и stateful операции върху потоци

- Stream операциите могат да се разделят на *stateless* и *stateful*.
- Stateless операциите не съхраняват данни между обработката на отделните елементи на потока
    - `filter()`, `map()`, `flatMap()`
- Stateful операциите могат да предават състояние от вече обработените елементи към обработката на следващия
    - `distinct()`, `sorted()`, `limit()`, `skip()`

---

### Паралелно изпълнение на stream операциите

- **Stateless операциите** се изпълняват независимо за отделните елементи и са подходящи за паралелна обработка.
  - При условие че не използват споделено променяемо състояние (*shared mutable state*).
- **Stateful операциите** могат да затруднят паралелното изпълнение и да доведат до допълнителни разходи за синхронизация, буфериране и координация
    - може да изискват буфериране или обработка на значителна част от потока, което може да намали ползата от паралелизма.

---

### Паралелно изпълнение: кога си струва?

- За малки потоци последователното изпълнение обикновено е по-бързо.
- Паралелизмът има смисъл, когато:
  - има достатъчно голям обем работа
  - операциите могат да се изпълняват независимо
  - разходите за разделяне и обединяване на работата се компенсират от спечеленото време.
- Stateful операциите и споделеното променяемо състояние могат да ограничат ефективността или коректността на паралелното изпълнение.

<br>

**Извод:** `parallelStream()` не означава автоматично по-бързо изпълнение. Измервай производителността и избягвай ненужния паралелизъм.

---

### Следващата седмица: Многонишково програмиране

```java
// Паралелните потоци ни дадоха паралелизъм наготово:
items.parallelStream()...

// ...но КОЙ управлява "работниците"? КОЛКО са? КОЙ разделя работата?
// И защо споделеното състояние може да бъде опасно?
```

<br>

<div style="background:#eef3f7; border-left:5px solid #3b6ea5; padding:10px 16px; border-radius:6px;">
🎬 Днес използвахме паралелизма наготово чрез Stream API. Следващата седмица поглеждаме под капака: нишки, race conditions, синхронизация и споделено променяемо състояние.
</div>

---

## Въпроси?

.font-xl[.ri-github-fill.icon-inline[[fmi/java-course](https://github.com/fmi/java-course)]]

.font-xl[.ri-youtube-fill.icon-inline[[MJT2027](https://www.youtube.com/playlist?list=PLO1UIjXfc0-k)]]
