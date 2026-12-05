# Beyond the Dice 🎲

Петък вечер е. 
Събрали сте се с приятели на по чаша чай (или пък бира) и ви се играе нещо.

Някои от вас предпочитат асоциации - Dixit или Activity; други се кефят на забавни игри с карти като Експлодиращи котета и Лабилни еднорози; трети залагат на класиката - Монополи и Катан.

С хиляди настолни игри на пазара понякога изборът на игра се оказва по-труден от самата игра.  
Ами ако си имахме инструментче, което да ни помага с избора?

Тази седмица ще създадем такова с помощта на ламбда изрази и Java Stream API. 

Ще работим с данни за над 20 000 игри от платформата [BoardGameGeek](https://boardgamegeek.com/), взети от [Kaggle](https://www.kaggle.com/datasets/andrewmvd/board-games). Можете да свалите файла [оттук](./bgg_dataset.csv).

Всеки ред от файла съдържа информация за една настолна игра, като полетата са разделени с точка и запетая (CSV формат с разделител ;):

```csv
ID;Name;Year Published;Min Players;Max Players;Play Time;Min Age;Users Rated;Rating Average;BGG Rank;Complexity Average;Owned Users;Mechanics;Domains
```

## Описание на полетата

| Поле | Описание |
|---|---|
| ID | Уникален идентификатор на играта |
| Name | Име на играта |
| Year Published | Година на издаване |
| Min Players | Минимален брой играчи |
| Max Players | Максимален брой играчи |
| Play Time | Продължителност на играта в минути |
| Min Age | Препоръчителна минимална възраст |
| Users Rated | Брой потребители, оценили играта |
| Rating Average | Средна оценка на играта |
| BGG Rank | Позиция в класацията на BoardGameGeek |
| Complexity Average | Средна оценка на сложността на играта |
| Owned Users | Брой потребители, притежаващи играта |
| Mechanics | Механики на играта, например `Dice Rolling` и `Cooperative Game` |
| Domains | Категории, например `Strategy Games` и `Family Games` |

Механиките описват какво правят играчите по време на игра и как взаимодействат - например хвърлят зарове, разменят ресурси, сътрудничат за постигането на обща цел и т.н.

Една настолна игра може да съчетава няколко различни механики и да попада в повече от една категория.

## Зареждане и обработка на данните

В пакета `bg.sofia.uni.fmi.mjt.boardgames.model` създайте record `BoardGame`:

```java
public record BoardGame(
    int id,
    String name,
    int yearPublished,
    int minPlayers,
    int maxPlayers,
    int playTime,
    int minAge,
    int usersRated,
    double ratingAverage,
    int bggRank,
    double complexityAverage,
    int ownedUsers,
    Set<String> mechanics,
    Set<String> domains
) {
    // ...
}
```

Инстанции на BoardGame се създават чрез публичен статичен factory метод със сигнатура:

```java
public static BoardGame of(String line)
```

Методът приема низ, представляващ един ред от dataset-а, и връща съответния BoardGame обект.

Приемете, че данните са в суров вид и е възможно да има липсващи или невалидни стойности.

При подаване на null, празен низ, некоректно форматиран ред на метода `BoardGame.of` хвърляйте `IllegalArgumentException`.

**Правила за обработка:**

- Първият ред на файла е заглавен и съдържа имената на полетата. Пропуска се при зареждане.
- Всеки ред с данни трябва да съдържа точно 14 полета, разделени с `;`.
- Премахвайте водещите и крайните интервали от стойностите.
- Всички полета освен `Mechanics` и `Domains` са задължителни.
- Числовите стойности трябва да могат да се преобразуват към съответния тип от record-а. Десетичният разделител е запетая, например `8,79`.
- `ID` и `BGG` Rank трябва да са положителни. Останалите числови стойности трябва да са неотрицателни, с изключение на Year Published, която може да бъде и отрицателна, което означава година преди новата ера :D.
- `Rating Average` трябва да е крайно число в интервала `[0, 10]`, а `Complexity Average` в `[0, 5]`.
- `Mechanics` и `Domains` съдържат елементи, разделени с `,`. Премахвайте интервалите около всеки елемент, игнорирайте празните елементи и съхранявайте резултата като множество. Празно поле означава празно множество.

При `null`, празен низ или нарушение на горните правила `BoardGame.of` трябва да хвърля `IllegalArgumentException`.

> Липсващите механики или категории не правят играта невалидна.

## Board Game Loader

В пакета `bg.sofia.uni.fmi.mjt.boardgames.io` създайте класа `GameLoader` със статичен метод:

```java
package bg.sofia.uni.fmi.mjt.boardgames.io;

import bg.sofia.uni.fmi.mjt.boardgames.model.BoardGame;

import java.io.IOException;
import java.io.Reader;
import java.util.List;

public class BoardGameLoader {

    /**
     * Loads board games from the supplied Reader.
     *
     * Skips the header row, blank lines and lines for which
     * BoardGame.of throws IllegalArgumentException.
     *
     * Preserves the order of the valid records in the dataset.
     *
     * Does not close the supplied Reader.
     *
     * @param reader the Reader containing board game data
     * @return a list of the successfully loaded board games,
     *         or an empty list if there are no valid records
     * @throws IllegalArgumentException if reader is null
     * @throws IOException if an I/O error occurs
     */
    public static List<BoardGame> load(Reader reader) throws IOException {
        throw new UnsupportedOperationException("Implement this method");
    }
}
```

## Board Game Analyzer

Вече имаме подходящ обектен модел и можем да заредим данните в паметта.

Сега ще създадем инструмент, който ни позволява да извличаме разнообразни статистики за настолните игри и да откриваме подходящи игри според предпочитанията си.

В пакета `bg.sofia.uni.fmi.mjt.boardgames.analyzer` създайте клас `BoardGameAnalyzerImpl`, който има публичен конструктор:

```java
public BoardGameAnalyzerImpl(List<BoardGame> games)
```

Класът трябва да имплементира следния интерфейс:

```java
package bg.sofia.uni.fmi.mjt.boardgames.analyzer;

import bg.sofia.uni.fmi.mjt.boardgames.model.BoardGame;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

public interface BoardGameAnalyzer {

    /**
     * Returns an unmodifiable list of all loaded board games,
     * preserving their original order.
     *
     * @return an unmodifiable list of all board games
     */
    List<BoardGame> allGames();

    /**
     * Returns an unmodifiable set of all unique mechanics
     * present in the dataset.
     *
     * @return an unmodifiable set of unique board game mechanics
     */
    Set<String> allMechanics();

    /**
     * Returns all games suitable for a group of players.
     *
     * A game is suitable if:
     * - the player count is between its minimum and maximum
     *   number of players, inclusive;
     * - its play time does not exceed maxPlayTime;
     * - its minimum age does not exceed youngestPlayerAge.
     *
     * The result is sorted by BGG rank (best-ranked first),
     * then by ID in ascending order in case of a tie.
     *
     * @param playerCount the number of players
     * @param maxPlayTime the available time in minutes
     * @param youngestPlayerAge the age of the youngest player
     * @return a list of suitable board games
     * @throws IllegalArgumentException if playerCount or
     *         maxPlayTime is non-positive, or if
     *         youngestPlayerAge is negative
     */
    List<BoardGame> findSuitableGames(
        int playerCount,
        int maxPlayTime,
        int youngestPlayerAge
    );

    /**
     * Returns the top N games by number of owned users,
     * in descending order.
     *
     * In case of a tie, prefer the game with the better
     * BGG rank, then the game with the smaller ID.
     *
     * If n exceeds the number of games in the dataset,
     * returns all games in the specified order.
     *
     * @param n the maximum number of games to return
     * @return a list of the N most owned board games
     * @throws IllegalArgumentException if n is negative
     */
    List<BoardGame> topNMostOwnedGames(int n);

    /**
     * Calculates the average game rating for each domain
     * present in the dataset.
     *
     * A game belonging to multiple domains contributes
     * its rating to each of them.
     *
     * All games have equal weight, regardless of the
     * number of users who rated them.
     *
     * @return a map from domain to average game rating
     */
    Map<String, Double> averageRatingByDomain();

    /**
     * Determines the highest-rated game for each
     * publication year present in the dataset.
     *
     * In case of equal ratings, prefer the game with
     * more users who have rated it.
     *
     * If there is still a tie, prefer the game
     * with the smaller ID.
     *
     * @return a map from publication year to board game
     */
    Map<Integer, BoardGame> highestRatedGameByYear();

    /**
     * Calculates the frequency of each mechanic
     * within each domain.
     *
     * Frequency is defined as the number of games
     * belonging to the domain that contain the mechanic.
     *
     * A game belonging to multiple domains contributes
     * to the mechanic frequencies of each of them.
     *
     * Domains whose games contain no mechanics are
     * mapped to an empty map.
     *
     * @return a map from domain to a nested map
     *         of mechanic frequencies
     */
    Map<String, Map<String, Long>> mechanicFrequencyByDomain();

    /**
     * Returns all games matching the supplied predicate,
     * sorted according to the supplied comparator.
     *
     * Games considered equal by the comparator preserve
     * their original relative order in the dataset.
     *
     * @param filter the predicate used to filter games
     * @param comparator the comparator used to sort games
     * @return a sorted list of matching board games
     * @throws IllegalArgumentException if filter or
     *         comparator is null
     */
    List<BoardGame> findGames(
        Predicate<BoardGame> filter,
        Comparator<BoardGame> comparator
    );

    /**
     * Returns up to N games most similar to the game
     * with the specified ID, based on their mechanics.
     *
     * Similarity is calculated using the Jaccard index.
     *
     * The reference game itself and games with zero
     * similarity are excluded from the result.
     *
     * Results are ordered by similarity in descending order.
     *
     * In case of a tie, prefer the game with the better
     * BGG rank, then the game with the smaller ID.
     *
     * @param gameId the ID of the reference game
     * @param n the maximum number of recommendations
     * @return a list of similar board games
     * @throws IllegalArgumentException if n is negative
     *         or no game with the specified ID exists
     */
    List<BoardGame> recommendSimilarGames(int gameId, int n);
}
```

Вашата задача е да реализирате методите на интерфейса с помощта на Java Stream API и ламбда изрази.

## Recommender System

Последният метод е малко по-интересен.

Вероятно сте забелязали, че платформи като Netflix, Spotify и YouTube често ви препоръчват съдържание, сходно с това, което вече харесвате. Системите, които предоставят подобна функционалност, се наричат recommender systems.

Намерили сте настолна игра, която много ви харесва, но след десетата поредна вечер, прекарана в играенето ѝ, ви се иска да опитате нещо ново. В същото време бихте предпочели новата игра да има сходни механики с любимата ви.

Как можем да открием такива игри сред над 20 000 възможности?

За целите на нашата задача ще създадем опростена система за препоръки, която сравнява настолните игри на базата на техните механики.

### Jaccard Similarity

За да определим доколко две настолни игри си приличат, ще използваме метрика, наречена [Jaccard index](https://en.wikipedia.org/wiki/Jaccard_index), известна още като Jaccard similarity coefficient.

Тя измерва сходството между две множества като отношение на броя на общите им елементи към броя на всички уникални елементи в тях.

$$J(A, B) = \frac{|A \cap B|}{|A \cup B|}$$

Стойността на метриката е число в интервала [0.0, 1.0], като 0.0 означава, че игрите нямат общи механики, а 1.0 - че имат идентични непразни множества от механики.

### Пример

Нека разгледаме две настолни игри от нашия dataset - **7 Wonders Duel** и **Azul**.

| 7 Wonders Duel      | Azul                     |
|---------------------|--------------------------|
| Card Drafting       | Card Drafting            |
| Set Collection      | Set Collection           |
| Drafting            | End Game Bonuses         |
| Sudden Death Ending | Pattern Building         |
| Tug of War          | Tile Placement           |
|                     | Turn Order: Claim Action |

Двете игри имат две общи механики - Card Drafting и Set Collection, и общо девет уникални механики.

Следователно сходството между тях е:

$$J(A, B) = \frac{2}{5 + 6 - 2} = \frac{2}{9} \approx 0.2222$$

Методът recommendSimilarGames трябва да използва тази метрика, за да сравни играта с подадения идентификатор с останалите игри в dataset-а и да върне до n игри с най-висока степен на сходство.

При сортиране използвайте изчислените стойности на метриката, без предварително закръгляне.

## Структура на проекта

Спазвайте имената на пакетите на всички по-горе описани типове, тъй като в противен случай решението ви няма да може да бъде автоматично тествано.

```bash
src
└── bg.sofia.uni.fmi.mjt.boardgames
    ├── analyzer
    │   ├── BoardGameAnalyzer.java
    │   ├── BoardGameAnalyzerImpl.java
    │   └── (...)
    ├── io
    │   ├── BoardGameLoader.java
    │   └── (...)
    ├── model
    │   ├── BoardGame.java
    │   └── (...)
    └── (...)

test
└── bg.sofia.uni.fmi.mjt.boardgames
    └── (...)
```

## ⚠️ Забележки

- В грейдъра качете директориите src и test, като ги селектирате и двете. Друг вариант е да ги сложите в общ .zip архив и да качите него.
- Не качвайте jar-ките на JUnit и Mockito библиотеките. На грейдъра ги има.
- Не качвайте CSV файла с оригиналния dataset.
- Избягвайте максимално много използването на цикли специално за тази задача