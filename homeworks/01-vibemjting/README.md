# Домашно 1

## Vibe MJT-ing 🤖✨

`Краен срок: 13.12.2026, 23:59`

### Описание на задачата

> Junior: „Кой модел да ползвам за този prompt?"
> Senior: „Ами... зависи от vibe-а." 😎

През 2026 вече не пишем код — ние *vibe-ваме*. Но зад всеки добър vibe стои скучно
инженерно решение: кой точно AI модел да обслужи дадена заявка? Най-умният модел е
бавен и скъп. Най-бързият не може да пише код. Най-евтиният няма достатъчно голям
контекстов прозорец. А когато заявките завалят на партиди, всеки модел има и **лимит**
колко може да поеме. Някой трябва да оркестрира всичко това — и този някой ще сте вие.

Ще създадем **интелигентен оркестратор за промптове** (`VibeOrchestrator`), който поддържа
множество (*fleet*) от AI модели и разпределя входящите заявки (*prompts*) към тях.
Системата работи на три нива на сложност:

1. **Рутиране на единична заявка.** Избор на най-подходящия модел на два етапа:
   филтриране по твърди ограничения (*hard constraints*), после класиране по
   дадена стратегия (`ScoringStrategy`).
2. **Разпределяне на партида (*batch*) под ограничения на капацитета.** Всеки модел
   може да поеме най-много определен брой заявки на партида. Целта е да разпределим
   партидата така, че **сумарният score на направените назначения (prompt -> model) да е максимален**.
3. **Анализ.** Кои способности липсват на моделите?

Платформата трябва да поддържа:
- Регистрация и дерегистрация на модели
- Рутиране на единична заявка
- Разпределяне на партида от заявки 
- Намиране на всички допустими модели за дадена заявка
- Анализ на липсващи способности (*capability gap analysis*)
- Статистики за множеството от модели

> ℹ️ **Домашното покрива материала от лекции 01–06.** В края има важна секция с
> ограничения: прочетете я, преди да започнете.

---

### VibeOrchestratorAPI

В пакета `bg.sofia.uni.fmi.mjt.vibe` създайте клас `VibeOrchestrator` с публичен
конструктор по подразбиране, който имплементира интерфейса `VibeOrchestratorAPI`:

```java
package bg.sofia.uni.fmi.mjt.vibe.api;

import bg.sofia.uni.fmi.mjt.vibe.entity.BatchAssignment;
import bg.sofia.uni.fmi.mjt.vibe.entity.CapabilityGap;
import bg.sofia.uni.fmi.mjt.vibe.entity.FleetStatistics;
import bg.sofia.uni.fmi.mjt.vibe.entity.Model;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;
import bg.sofia.uni.fmi.mjt.vibe.entity.RoutingResult;
import bg.sofia.uni.fmi.mjt.vibe.exceptions.ModelAlreadyExistsException;
import bg.sofia.uni.fmi.mjt.vibe.exceptions.ModelNotFoundException;
import bg.sofia.uni.fmi.mjt.vibe.exceptions.NoEligibleModelException;
import bg.sofia.uni.fmi.mjt.vibe.scoring.ScoringStrategy;

import java.util.List;

public interface VibeOrchestratorAPI {

    /**
     * Registers a model.
     *
     * @param model the model to register
     * @return the registered model (the same instance passed in)
     * @throws IllegalArgumentException    if model is null
     * @throws ModelAlreadyExistsException if a model with the same id already exists
     */
    Model registerModel(Model model);

    /**
     * Removes a model.
     *
     * @param modelId the id of the model to remove
     * @return the removed model
     * @throws IllegalArgumentException if modelId is null or blank
     * @throws ModelNotFoundException   if no model with this id exists
     */
    Model deregisterModel(String modelId);

    /**
     * Routes a prompt to the single best eligible model, ranked by the given strategy.
     * The result also carries the remaining eligible models as ranked alternatives
     * (best first), excluding the chosen one.
     *
     * @throws IllegalArgumentException if prompt or strategy is null
     * @throws NoEligibleModelException if no model satisfies the prompt's hard constraints
     */
    RoutingResult route(Prompt prompt, ScoringStrategy strategy);

    /**
     * Returns every eligible model for the prompt, ranked by id in ascending
     * alphabetical order (case-sensitive). Eligibility does not depend on scoring.
     *
     * @return an unmodifiable list; empty if none
     * @throws IllegalArgumentException if prompt is null
     */
    List<Model> findEligibleModels(Prompt prompt);

    /**
     * Assigns a batch of prompts to models under per-model capacity limits, using the
     * GREEDY algorithm described in the "Batch assignment" section below. The result is
     * NOT guaranteed to have the maximum possible total score. Each prompt is assigned
     * to at most one model; each model serves at most its capacity() prompts across the
     * whole batch.
     * Prompts that cannot be placed are reported as unassigned (NOT an error).
     *
     * @param prompts  the batch to assign
     * @param strategy the scoring strategy used to rank (prompt, model) pairs
     * @return a BatchAssignment describing which prompt went to which model (and the
     *         unassigned prompts), computed with the greedy algorithm specified below
     * @throws IllegalArgumentException if prompts is null, contains null, or strategy is null
     */
    BatchAssignment routeBatch(List<Prompt> prompts, ScoringStrategy strategy);

    /**
     * Same contract as routeBatch, but returns an assignment whose total score is the
     * MAXIMUM achievable under the capacity constraints (ties broken deterministically
     * as specified in the "Bonus" section below).
     *
     * <p>This method is OPTIONAL (bonus). If you choose not to implement it, throw an
     * UnsupportedOperationException from its body so the project still compiles.
     *
     * @throws IllegalArgumentException if prompts is null, contains null, or strategy is null
     */
    BatchAssignment routeBatchOptimal(List<Prompt> prompts, ScoringStrategy strategy);

    /**
     * Analyzes which single capability, currently missing from the fleet, would
     * unlock the most otherwise-unroutable prompts. See the "Capability Gap
     * Analysis" section below for the exact definition of "unlock".
     *
     * @return an unmodifiable list of gaps, sorted by unlockedPromptCount desc, then
     *         by capability declaration order; at most 'limit' entries
     * @throws IllegalArgumentException if prompts is null, contains null, or limit is non-positive
     */
    List<CapabilityGap> analyzeCapabilityGaps(List<Prompt> prompts, int limit);

    /**
     * Computes aggregate statistics over the current fleet and the observed prompts.
     *
     * @throws IllegalArgumentException if observedPrompts is null or contains null
     */
    FleetStatistics getFleetStatistics(List<Prompt> observedPrompts);
}
```

**Правило за допустимост (hard constraints).** Моделът `m` е допустим за заявка `p`,
когато са изпълнени *всички* условия:

- `m.capabilities()` съдържа всяка способност от `p.requiredCapabilities()`;
- `m.contextWindowTokens() >= p.estimatedTokens()`;
- `m.costPerKToken().compareTo(p.maxCostPerKToken()) <= 0` (цената е `BigDecimal` — виж по-долу);
- `m.latencyMillis() <= p.maxLatencyMillis()`.

**Ред на класиране (единична заявка).** Навсякъде, където се връщат класирани модели,
редът е:
1. по score в намаляващ ред (по-висок score първи);
2. при равенство — по `id` на модела в нарастващ азбучен ред (case-sensitive).

---

### 💰 Пари = `BigDecimal` (а не `double`)

Всички **парични** стойности в това домашно са от тип `java.math.BigDecimal`, а не
`double`. Това са полетата за цена: `costPerKToken` (на `Model`) и `maxCostPerKToken`
(на `Prompt`).

**Защо?** `double` не може да представи точно десетични дроби като `0.1`:

```java
System.out.println(0.1 + 0.2);   // 0.30000000000000004  — не е 0.3!
```

За пари това е неприемливо — грешките се натрупват. `BigDecimal` пази точна десетична
стойност. Правила за това домашно:

- Създавайте `BigDecimal` **от `String`**, не от `double`: `new BigDecimal("0.1")`
  (конструкторът от `double` наследява неточността!).
- Сравнявайте с `.compareTo(...)`, **никога** с `.equals(...)` — защото
  `new BigDecimal("1.0").equals(new BigDecimal("1.00"))` е `false` (различен *scale*),
  но `.compareTo(...)` връща `0`.
- За закръгляне (ако ви потрябва) ползвайте `setScale(scale, RoundingMode.HALF_UP)`.

**Scores обаче остават `double`** — те са нормализирани в `[0, 1]` и неточността там е
пренебрежима за класирането. Внимавайте да не смесвате двата типа.

Ресурси:
- [BigDecimal — Java API](https://docs.oracle.com/en/java/javase/27/docs/api/java.base/java/math/BigDecimal.html)
- [Why not use double for money (Baeldung)](https://www.baeldung.com/java-bigdecimal-biginteger)

---

### Помощни типове

Създайте следните типове (кой в кой пакет — справка в секцията „Пакети" по-долу).

| Тип | Конструктор | Описание | Record |
|-----|-------------|----------|--------|
| `Capability` | *(enum)* | Способност на модел / изискване на заявка | — |
| `Model` | `Model(String id, Set<Capability> capabilities, BigDecimal costPerKToken, int latencyMillis, int contextWindowTokens, double qualityScore, int capacity)` | AI модел във fleet-а | да |
| `Prompt` | `Prompt(String id, Set<Capability> requiredCapabilities, int estimatedTokens, BigDecimal maxCostPerKToken, int maxLatencyMillis)` | Входяща заявка | да |
| `RoutingResult` | `RoutingResult(Prompt prompt, Model chosenModel, double score, List<Model> alternatives)` | Резултат от рутиране на единична заявка | да |
| `BatchAssignment` | `BatchAssignment(Map<String, String> promptToModel, List<String> unassignedPromptIds, double totalScore)` | Резултат от разпределяне на партида | да |
| `CapabilityGap` | `CapabilityGap(Capability capability, int unlockedPromptCount)` | Липсваща способност + брой отключени заявки | да |
| `FleetStatistics` | `FleetStatistics(int totalModels, Capability mostCommonCapability, Capability mostDemandedCapability, String cheapestModelId, double averageContextWindow)` | Статистики за fleet-а | да |

#### `Capability` (enum)

```java
package bg.sofia.uni.fmi.mjt.vibe.entity;

public enum Capability {
    CODING,
    VISION,
    AUDIO,
    FUNCTION_CALLING,
    STRUCTURED_OUTPUT,
    REASONING,
    WEB_SEARCH,
    MULTILINGUAL
}
```

Редът на деклариране е важен — той се използва за tie-break при равенства
(`mostCommonCapability`, `mostDemandedCapability` и подреждането на capability gaps).

#### `BatchAssignment` — детайли

- `promptToModel` — съпоставка `prompt.id() → model.id()` за **назначените** заявки.
- `unassignedPromptIds` — id-тата на заявките, които не са били назначени (няма
  допустим модел, или всички допустими модели нямат достатъчно capacity), в **реда на входната партида**.
- `totalScore` — сумата от scores на всички възложени promt-ове на модели.
- Защитни копия + unmodifiable за `Map`-а и `List`-а (виж по-долу).

#### Общи изисквания за всички record-и

**✅ Валидация**. При неуспешна валидация да се
хвърля `IllegalArgumentException`:
- референтни типове - не null
- `String` не blank. **Изключение:** `cheapestModelId` на `FleetStatistics` е умишлено nullable (виж по-долу).
- `mostCommonCapability` и `mostDemandedCapability` на
  `FleetStatistics` са умишлено nullable (виж по-долу).
- `Set` / `Map` / `List` параметри: Непразни, освен където изрично е позволено празно (`unassignedPromptIds` и `alternatives` може да са празни;
  `promptToModel` може да е празна).
- `estimatedTokens`, `contextWindowTokens` трябва да са `> 0`;
- `latencyMillis`, `maxLatencyMillis`, `totalModels`, `unlockedPromptCount` трябва да са
  `>= 0`;
- `capacity` трябва да е `>= 1` (модел с капацитет 0 е безсмислен).
- Пари (`costPerKToken`, `maxCostPerKToken`, тип `BigDecimal`): `>= 0`.
- `qualityScore`: в интервала `[0, 1]`.
- `score` на `RoutingResult` и `totalScore` на `BatchAssignment`: `>= 0`
  (единичен score е в `[0, 1]`; сумарният може да е по-голям).
- `averageContextWindow`: `>= 0`.

**✅ Immutability.** `Model`, `Prompt`, `RoutingResult`, `BatchAssignment` трябва да бъдат immutable.
- Промяна на подадената колекция след създаване на обекта не трябва да влияе на обекта.
- Getter-ите на колекции (`Set`/`List`/`Map`) връщат защитено копие или unmodifiable изглед.

✅ Два модела са равни точно когато имат еднакво `id`;

---

### Стратегии за оценяване (Strategy pattern)

Всички стратегии имплементират следния интерфейс:

```java
package bg.sofia.uni.fmi.mjt.vibe.scoring;

import bg.sofia.uni.fmi.mjt.vibe.entity.Model;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;

public interface ScoringStrategy {

    /**
     * Scores an already-eligible model against a prompt.
     *
     * @return a score in the range [0, 1], where 1 is the best possible fit
     * @throws IllegalArgumentException if either argument is null
     */
    double score(Model model, Prompt prompt);
}
```

> Стратегията **не** решава допустимост — твърдите ограничения вече са проверени от
> оркестратора. Тя само класира допустимите модели. По-висок score = по-добър избор.

Създайте трите класа по-долу в пакета `bg.sofia.uni.fmi.mjt.vibe.scoring`, всеки с
публичен конструктор по подразбиране.

> 💡 Цената е `BigDecimal`. За формулите по-долу я превърнете до `double` **само**
> вътре в самото изчисление на score (`costPerKToken().doubleValue()`), тъй като
> score-овете по дефиниция са `double` в `[0, 1]`.

#### `CheapestScoringStrategy`

Колкото по-евтин е моделът, толкова по-висок е score-ът.

```
score = 1 / (1 + costPerKToken)
```

- Безплатен модел (`costPerKToken == 0`) → score = `1.0`.
- Монотонно намалява с нарастване на цената, като винаги е в интервала `(0, 1]`.

#### `FastestScoringStrategy`

Колкото по-ниска е латентността, толкова по-висок score. Латентността се нормализира
в секунди (делим на 1000), за да е хубава кривата.

```
score = 1 / (1 + latencyMillis / 1000)
```

- Моментален модел (`latencyMillis == 0`) → score = `1.0`.

#### `BalancedScoringStrategy` (the "vibe score" ✨)

Претеглена сума от четири под-оценки, всяка нормализирана в интервала `[0, 1]`:

```
costScore     = 1 / (1 + costPerKToken)
speedScore    = 1 / (1 + latencyMillis / 1000)
qualityScore  = model.qualityScore()                               // вече в [0, 1]
headroomScore = min(1, contextWindowTokens / (2 * estimatedTokens))

vibeScore = 0.3 * costScore
          + 0.2 * speedScore
          + 0.3 * qualityScore
          + 0.2 * headroomScore
```

- `headroomScore` възнаграждава контекстов прозорец с комфортен запас: модел с
  прозорец поне **2×** размера на заявката получава пълни точки по това измерение.
- Теглата се сумират до `1.0`, затова резултатът винаги е в интервала `[0, 1]`.

#### Пример за оценяване

Множество от AI модели (капацитетът е нерелевантен за единичното рутиране):

| id | capabilities | cost | latency (ms) | context | quality | capacity |
|----|--------------|------|--------------|---------|---------|----------|
| `atlas`  | CODING, REASONING, STRUCTURED_OUTPUT | 1.50 | 1500 | 200000 | 0.95 | 1 |
| `bolt`   | CODING, FUNCTION_CALLING             | 4.00 | 200  | 100000 | 0.70 | 2 |
| `pebble` | CODING, MULTILINGUAL                 | 0.50 | 2500 | 60000  | 0.55 | 3 |
| `spark`  | CODING, FUNCTION_CALLING             | 0.10 | 100  | 32000  | 0.60 | 4 |

Заявка `p1`: изисква `{CODING}`, `estimatedTokens = 40000`, `maxCost = 5.00`,
`maxLatency = 3000`.

**Етап 1 — допустимост.** `spark` е най-евтиният и най-бързият модел, но контекстът му
(`32000`) е по-малък от `estimatedTokens` (`40000`) → **недопустим**. Остават `atlas`,
`bolt` и `pebble`.

**Етап 2 — класиране.** Оценките (закръглени до 4 знака):

| id | cheapest | fastest | balanced |
|----|----------|---------|----------|
| `atlas`  | 0.4000     | 0.4000     | **0.6850** |
| `bolt`   | 0.2000     | **0.8333** | 0.6367     |
| `pebble` | **0.6667** | 0.2857     | 0.5721     |

Например за `pebble` при balanced: `costScore = 1 / 1.5 = 0.6667`,
`speedScore = 1 / 3.5 = 0.2857`, `qualityScore = 0.55`,
`headroomScore = min(1, 60000 / 80000) = 0.75` (единственият модел без пълен запас на
контекста) → `0.3·0.6667 + 0.2·0.2857 + 0.3·0.55 + 0.2·0.75 = 0.5721`.

Всяка стратегия избира **различен** модел:

- `route(p1, cheapest)` → `chosenModel = pebble`, `score = 0.6667`, `alternatives = [atlas, bolt]`
- `route(p1, fastest)` → `chosenModel = bolt`, `score = 0.8333`, `alternatives = [atlas, pebble]`
- `route(p1, balanced)` → `chosenModel = atlas`, `score = 0.6850`, `alternatives = [bolt, pebble]`
- `findEligibleModels(p1)` → `[atlas, bolt, pebble]` (по `id`, независимо от score)

---

### 🏗️ Batch assignment — разпределяне на партида под капацитет

Метод: `routeBatch(List<Prompt> prompts, ScoringStrategy strategy)`.

Досега рутирахме **по една** заявка. Сега идва цяла **партида**. Разликата: всеки
модел има **капацитет** `capacity()` — максималния брой заявки, които може да поеме
за една партида. Целта е **сумарният score да е възможно най-висок**. Лакомият
алгоритъм по-долу е бърза и проста евристика за това.

**Правила:**
- Всяка заявка се назначава на **най-много един** модел.
- Всеки модел поема **най-много `capacity()`** заявки общо в тази партида.
- Заявка може да бъде назначена само на **допустим** за нея модел (hard constraints).
- Заявка, за която няма допустим модел (или всички допустими са запълнени), остава
  **неназначена** — това **не** е грешка.
- `totalScore` = сумата от scores на направените назначения.

#### Лаком (greedy) алгоритъм

Имплементирайте **точно** следния детерминистичен лаком алгоритъм (тестовете зависят
от точния ред):

1. Съставете всички двойки *(заявка, допустим модел)* заедно със score-а им по
   подадената стратегия.
2. Сортирайте двойките по:
   - **score в намаляващ ред**; при равенство —
   - **`prompt.id()` в нарастващ азбучен ред** (case-sensitive); при равенство —
   - **`model.id()` в нарастващ азбучен ред** (case-sensitive).
3. Обхождайте сортирания списък. Назначавайте двойка *тогава и само тогава*, когато
   нейната заявка още не е назначена **и** моделът ѝ има остатъчен капацитет.
   Намалете капацитета на модела с 1.
4. Върнете `BatchAssignment` с назначенията, неназначените заявки (в реда на входа) и
   `totalScore`.

#### 👀 Лакомото не е винаги оптимално

Разгледайте тази ситуация (капацитет 1 за всеки модел):

| | model `A` | model `B` |
|---|---|---|
| prompt `p1` | **0.90** | 0.85 |
| prompt `p2` | 0.80 | *(недопустим)* |

- **Лакомо:** най-високата двойка е `(p1, A) = 0.90` → назначава я. После `p2` може
  само на `B`, но `p2` е **недопустим** за `B` → `p2` остава неназначена.
  **totalScore = 0.90.**
- **Оптимално:** `(p1, B) = 0.85` + `(p2, A) = 0.80` = **1.65**.

Лакомият подход „изхарчи" модел `A` за заявка, която имаше резервен вариант, и остави
без модел заявка, която нямаше. Това е класическа слабост на лакомите алгоритми —
локално най-добрият избор не е глобално оптимален.

---

### Бонус: `routeBatchOptimal` — надмини greedy

Имплементирайте `routeBatchOptimal(...)`, който връща разпределяне с
**максимален възможен сумарен score** при същите капацитетни ограничения.

**Tie breaking.** Възможно е няколко различни разпределяния да дават един и същ
максимален `totalScore`. В такъв случай трябва да върнете **точно едно**, при това детерминирано,
за да съвпада с очаквания от тестовете резултат. Правилото е: от всички оптимални разпределяния
изберете онова, което **лакомият алгоритъм би построил**, ако обикаля двойките *(заявка, модел)* в
обичайния си ред (score надолу → `prompt.id()` нагоре → `model.id()` нагоре) и взима всяка двойка,
стига и заявката, и моделът да са още свободни. С други думи — пуснете наум същата "лакомa" стъпка, но
само върху двойките, които участват в някое оптимално решение.

> 💡 Входните партиди в тестовете са умишлено **малки**, за да е изчислимо точното решение в разумно време.

Това е **класическата задача за разпределение (assignment problem)** с ограничения за капацитета, формулирана като задача за максимално тегловно двустранно съпоставяне. Възможни са няколко подхода за решаването ѝ — изборът е ваш:

- **Augmenting paths / Унгарски алгоритъм** (maximum-weight bipartite matching).
- **Min-cost max-flow** (моделирате score като „печалба", капацитетите като ребра).
- **Ограничен backtracking** с отрязване — достатъчен за малките партиди в тестовете, но помислете за сложността.

Ресурси (ще ви трябва research — това е част от предизвикателството):
- [Assignment problem — Wikipedia](https://en.wikipedia.org/wiki/Assignment_problem)
- [Hungarian algorithm — Wikipedia](https://en.wikipedia.org/wiki/Hungarian_algorithm)
- [Kuhn's algorithm (augmenting paths) — cp-algorithms](https://cp-algorithms.com/graph/kuhn_maximum_bipartite_matching.html)
- [Min-cost max-flow — cp-algorithms](https://cp-algorithms.com/graph/min_cost_flow.html)

> Ако решите да **не** имплементирате бонуса, методът `routeBatchOptimal` трябва да хвърля
> `UnsupportedOperationException`, за да се компилира проектът.

---

### Capability Gap Analysis 🎯

*a.k.a. „Коя способност на моделите ми липсва, за да обслужа тези заявки?"*

Метод: `analyzeCapabilityGaps(List<Prompt> prompts, int limit)`.

Заявка е **нерутируема (unroutable)**, когато в момента нито един модел не е допустим
за нея. Разглеждаме само способности, които **нито един** регистриран модел не предоставя.

Казваме, че липсваща способност `c` **отключва (unlocks)** нерутируема заявка `p`,
когато `c` е *единствената* причина `p` да е нерутируема — тоест съществува модел,
който вече покрива всички *други* изисквания на `p` (контекст, цена, латентност и
всички *останали* изисквани способности) и би станал допустим, ако имаше и `c`.

> Важно: ако на заявка ѝ липсват **две или повече** способности от всички модели, то
> никоя *единична* способност не я отключва — такава заявка не се брои за нито една
> способност.

Резултатът е списък от `CapabilityGap`, сортиран:
1. по `unlockedPromptCount` в намаляващ ред;
2. при равенство — по реда на деклариране на способността в `Capability`.

Способности с нула отключени заявки **не** се включват.

#### Пример

Два модела (предоставят общо: `CODING`, `REASONING`, `MULTILINGUAL`):

| id | capabilities | cost | latency | context | quality | capacity |
|----|--------------|------|---------|---------|---------|----------|
| `m-code` | CODING, REASONING | 2.0 | 500 | 100000 | 0.90 | 3 |
| `m-lang` | MULTILINGUAL, CODING | 1.0 | 400 | 50000 | 0.80 | 3 |

Заявки (всички с `estimatedTokens = 10000`, `maxCost = 10.0`, `maxLatency = 2000` —
тоест контекст/цена/латентност са ОК за `m-code`):

| id | requiredCapabilities | статус |
|----|----------------------|--------|
| `q1` | CODING, VISION | нерутируема — липсва само `VISION` |
| `q2` | VISION | нерутируема — липсва само `VISION` |
| `q3` | CODING, FUNCTION_CALLING | нерутируема — липсва само `FUNCTION_CALLING` |
| `q4` | CODING | **рутируема вече** (не участва) |
| `q5` | VISION, FUNCTION_CALLING | нерутируема — липсват **две** способности |

Резултат от `analyzeCapabilityGaps(prompts, 10)`:

```
[ CapabilityGap(VISION, 2), CapabilityGap(FUNCTION_CALLING, 1) ]
```

`VISION` отключва `q1` и `q2`; `FUNCTION_CALLING` отключва `q3`; `q5` не се отключва
от нито една единична способност и затова не се брои.

---

### Статистики за fleet-а

Метод: `getFleetStatistics(List<Prompt> observedPrompts)` връща `FleetStatistics`:

- `totalModels` — брой регистрирани модели.
- `mostCommonCapability` — способността, **предоставяна** от най-много модели. При
  равенство — тази, декларирана **първа** в `Capability`. `null`, ако няма модели.
- `mostDemandedCapability` — способността, **изисквана** от най-много заявки в
  `observedPrompts`. Брои се всеки елемент на списъка, независимо дали е рутируем.
  При равенство — декларираната **първа** в `Capability`. `null`, ако
  `observedPrompts` е празен.
- `cheapestModelId` — `id` на модела с най-ниска `costPerKToken`. При равенство —
  най-малкото `id` (case-sensitive). `null`, ако няма модели.
- `averageContextWindow` — средноаритметично на `contextWindowTokens` над всички
  модели; `0.0`, ако няма модели.

> ℹ️ Полетата за модели (`mostCommonCapability`, `cheapestModelId`, `averageContextWindow`,
> `totalModels`) зависят **само** от регистрираните модели, а `mostDemandedCapability` — **само** от
> `observedPrompts`. Двете null-условия са независими: напр. ако има модели, но `observedPrompts` е
> празен, `mostDemandedCapability` е `null`, а полетата за модели си имат стойности (и обратно).

> 💡 Сравнението между `mostCommonCapability` (предлагане) и `mostDemandedCapability`
> (търсене) показва доколко fleet-ът отговаря на реалните заявки.

От примера по-горе за gap analysis: `CODING` се изисква от 3 заявки (`q1`, `q3`, `q4`),
`VISION` — също от 3 (`q1`, `q2`, `q5`), `FUNCTION_CALLING` — от 2. При равенство печели
декларираната първа, `CODING`:

`FleetStatistics(2, CODING, CODING, "m-lang", 75000.0)`

---

### Тестване

Създайте автоматични тестове, с които да тествате решението си.

---

### Пакети

```
src/bg/sofia/uni/fmi/mjt/
└── vibe
    ├── VibeOrchestrator.java
    │
    ├── api
    │   └── VibeOrchestratorAPI.java
    │
    ├── entity
    │   ├── Capability.java
    │   ├── Model.java
    │   ├── Prompt.java
    │   ├── RoutingResult.java
    │   ├── BatchAssignment.java
    │   ├── CapabilityGap.java
    │   ├── FleetStatistics.java
    │   └── (...)
    │
    ├── scoring
    │   ├── ScoringStrategy.java
    │   ├── CheapestScoringStrategy.java
    │   ├── FastestScoringStrategy.java
    │   ├── BalancedScoringStrategy.java
    │   └── (...)
    │
    └── exceptions
        ├── ModelAlreadyExistsException.java
        ├── ModelNotFoundException.java
        ├── NoEligibleModelException.java
        └── (...)
test/bg/sofia/uni/fmi/mjt/
└── vibe
    └── (...)
```

---

### :warning: Забележки и ограничения

- Не променяйте по никакъв начин интерфейсите, дадени в условието
  (`VibeOrchestratorAPI`, `ScoringStrategy`), нито сигнатурите на изброените типове.
- :exclamation: **Домашното покрива само материала от първите 6 лекции.** Решения,
  използващи [Java Stream API](https://docs.oracle.com/en/java/javase/27/docs/api/java.base/java/util/stream/package-summary.html),
  [lambda изрази](https://docs.oracle.com/javase/tutorial/java/javaOO/lambdaexpressions.html),
  method references, `Optional`, както и всичко останало, което *не* е учено до
  момента в курса, **няма да се приемат и оценяват**.
- :white_check_mark: За разлика от горното, **писането на ваши собствени generic типове и
  методи** (`class Foo<T>`, `<T> ... bar(...)`, ограничени типове `<T extends ...>`) **е**
  материал от Лекция 5 и **е позволено и насърчено**.
- ⚡ Уверете се, че решението ви се компилира **в грейдъра**. Ако не го докарате до успешна компилация преди крайния срок, решението ви няма да бъде преглеждано и ще бъде оценено с нула точки.

### Предаване

Качете `src` и `test` директориите на проекта в съответния assignment в грейдъра. Обърнете внимание, че при качване на решението ви, в грейдъра ще се изпълни само _smoke_ тест, чиято цел е да изчистите евентуални проблеми с компилацията. Референтните тестове и checkstyle статичният код анализ ще се изпълнят еднократно след изтичане на крайния срок за предаване.

### Оценяване

Решението може да ви донесе до 100 точки, като ще бъде оценявано за:

* функционална пълнота и коректност, и за автоматични тестове с добър code coverage (60% от оценката)
* добър обектно-ориентиран дизайн, спазване на правилата за чист код и подбиране на оптимални за задачата структури от данни (40% от оценката)
* разбиране и способност да го обясните, разширите, рефакторирате и дебъгвате (фактор [0.0, 1.0], по който ще се умножат точките ви)

Ориентир за фактора на устната защита:
* 🟢 **владеете кода** — обяснявате го, включително как сте стигнали до дадено решение, правите промени на живо, намирате бъг → **×1.0**
* 🟡 **частично** — обяснявате повечето код, но се затруднявате с ключовите му части или модифицирате само с подсказки → **×~0.5–0.8**
* 🔴 **не владеете предаденото** — не можете да обясните, дебъгнете или модифицирате → **×0.0–0.3**

> ⏳ В периода за работа по домашното ще имате и две Labs задачи, така че
> не оставяйте домашното за последния уикенд. Лакомият подход към
> разпределянето на времето ви също не е оптимален. 😉

---

## 🤖 Отговорно използване на AI и академична почтеност

Режим на курса: ИИ-3 (съгласно Насоките на СУ от 23.09.2026 г.) — разрешено е генерирането на съдържание, включително програмен код, при задължително деклариране на употребата и устна защита.

Този курс приема, че през 2026 г. ще използвате инструменти с изкуствен интелект (AI). Те са част от съвременния процес на разработка и няма да се преструваме, че не съществуват. Политиката ни следва практиките на водещите световни университети към края на 2026 г.

Разрешено е да използвате AI като помощник — за да разберете дадена концепция, да получите обяснение на грешка, да ви предложи идея или да прегледа кода ви. Но:

1. **Вие носите отговорност за всеки предаден ред код.** Отговаряте изцяло за коректността, дизайна и поведението на целия код — все едно сте го написали сами. „AI го написа“ не е оправдание за грешка, за код, който не разбирате, или за неспазване на правилата за чист код.

2. **Трябва да можете да защитите кода си.** Код, който не можете да обясните, разширите или отстраните грешки в него на живо, се третира като недопустимо подпомагане съгласно правилата на курса и университета — независимо кой (или какво) го е написал. Вижте секцията „Оценяване“: устната защита мащабира цялата оценка (множител [0.0–1.0]) — при пълна липса на разбиране тя може да я свали до 0.

Накратко: AI е позволен инструмент, но некритичното „vibe-кодене“ без разбиране ще проличи по време на защитата — и ще се отрази на оценката. Целта на MJT е да излезете от курса като по-добри софтуерни инженери, а не като по-добри prompter-и.

---

### Желаем ви успех! :four_leaf_clover:

P.S. Кафе ≠ сън. Но добрият vibe score ≈ добър сън. ☕ → 😴
