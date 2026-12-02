package project3.group23.typetest;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

public class State
{
    private static final List<String> MAIN_MENU_OPTIONS = List.of( "Start", "Quit" );
    private static final List<String> DIFFICULTY_OPTIONS = List.of( "Easy", "Medium", "Hard" );
    private static final List<String> EASY_WORDS = getFileWords(
    "assets/words.easy.txt",
            List.of("cat", "dog", "run", "tree", "book")
        );

    private static final List<String> MEDIUM_WORDS = getFileWords(
        "assets/words.medium.txt",
        List.of("computer", "window", "keyboard", "program")
    );

    private static final List<String> HARD_WORDS = getFileWords(
        "assets/words.hard.txt",
        List.of("architecture", "implementation", "synchronization")
    );
    private static final String HIGH_SCORE_KEY_PREFIX = "highScore.";

    private record HighScore(int wordsTyped, double accuracy) {
    }

    private final Preferences highScorePreferences;
    private final Map<Difficulty, HighScore> highScores = new EnumMap<>( Difficulty.class );
    private long generation;
    private boolean dirty;
    private boolean running;
    private Screen screen;
    private int selectedOption;
    private Difficulty difficulty;
    private int currentWord;
    private List<String> currentWordList;
    private String typedText;
    private char lastIncorrect;
    private int correctCharacters;
    private int incorrectCharacters;
    private int wordsTyped;
    private double countDown;

    public State()
    { this( Preferences.userNodeForPackage( State.class ).node( "highScores" ) ); }

    State(Preferences highScorePreferences)
    {
        this.highScorePreferences = Objects.requireNonNull( highScorePreferences, "highScorePreferences" );
        for (Difficulty level : Difficulty.values())
        {
            highScores.put(
                level,
                new HighScore(
                    highScorePreferences.getInt( highScoreKey( level ), 0 ),
                    highScorePreferences.getDouble( highScoreAccuracyKey( level ), 0.0 ) ) );
        }

        generation = 0;
        dirty = false;
        running = true;
        screen = Screen.MAIN_MENU;
        selectedOption = 0;
        difficulty = Difficulty.EASY;
        currentWordList = wordsForDifficulty();
        currentWord = 0;
        typedText = "";
        correctCharacters = 0;
        incorrectCharacters = 0;
        wordsTyped = 0;
        countDown = 0.0;
        lastIncorrect = 0;
    }

    public char getLastIncorrect()
    { return lastIncorrect; }

    public long getGeneration()
    { return generation; }

    public boolean isRunning()
    { return running; }

    public Screen getScreen()
    { return screen; }

    public int getSelectedOption()
    { return selectedOption; }

    public List<String> getMenuOptions()
    { return screen == Screen.DIFFICULTY_MENU ? DIFFICULTY_OPTIONS : MAIN_MENU_OPTIONS; }

    public Difficulty getDifficulty()
    { return difficulty; }

    public String getCurrentWord()
    { return currentWordList.get(currentWord); }

    public String getTypedText()
    { return typedText; }

    public int getCorrectCharacters()
    { return correctCharacters; }

    public int getIncorrectCharacters()
    { return incorrectCharacters; }

    public int getWordsTyped()
    { return wordsTyped; }

    public int getHighScore( Difficulty difficulty )
    { return highScores.get( Objects.requireNonNull( difficulty, "difficulty" ) ).wordsTyped(); }

    public double getHighScoreAccuracy( Difficulty difficulty )
    { return highScores.get( Objects.requireNonNull( difficulty, "difficulty" ) ).accuracy(); }

    public double getAccuracy()
    {
        int attemptedCharacters = correctCharacters + incorrectCharacters;
        if ( attemptedCharacters == 0 )
        {
            return 0.0;
        }
        return (double) correctCharacters / attemptedCharacters * 100;
    }

    public double getCountDown()
    { return countDown; }

    public void moveSelection( int delta )
    {
        List<String> options = getMenuOptions();
        if ( options.isEmpty() || delta == 0 )
        {
            return;
        }
        selectedOption = Math.floorMod( selectedOption + delta, options.size() );
        markDirty();
    }

    public void confirm()
    {
        switch (screen)
        {
            case MAIN_MENU :
                if ( selectedOption == 0 )
                {
                    screen = Screen.DIFFICULTY_MENU;
                    selectedOption = difficulty.ordinal();
                }
                else
                {
                    running = false;
                }
                markDirty();
                break;
            case DIFFICULTY_MENU :
                setDifficulty( Difficulty.values()[selectedOption] );
                currentWordList = wordsForDifficulty();
                currentWord = 0;
                lastIncorrect = 0;
                correctCharacters = 0;
                incorrectCharacters = 0;
                wordsTyped = 0;
                typedText = "";
                screen = Screen.COUNTDOWN;
                selectedOption = 0;
                countDown = 3;
                markDirty();
                break;
            case RESULTS :
                screen = Screen.MAIN_MENU;
                selectedOption = 0;
                markDirty();
                break;
            default :
                break;
        }
    }

    public void back()
    {
        switch (screen)
        {
            case DIFFICULTY_MENU :
                screen = Screen.MAIN_MENU;
                selectedOption = 0;
                markDirty();
                break;
            case COUNTDOWN :
            case GO_SCREEN :
            case TYPING :
            case RESULTS :
                screen = Screen.MAIN_MENU;
                selectedOption = 0;
                countDown = 0;
                markDirty();
                break;
            default :
                break;
        }
    }

    public void setDifficulty( Difficulty difficulty )
    {
        this.difficulty = Objects.requireNonNull( difficulty, "difficulty" );
        markDirty();
    }

    public void type( char character )
    {
        String currentWord = getCurrentWord();
        if ( typedText.length() < currentWord.length() )
        {
            char expected = currentWord.charAt( typedText.length() );
            if ( character == expected )
            {
                correctCharacters++;
                typedText += character;
                lastIncorrect = 0;

                if ( typedText.length() == currentWord.length() )
                {
                    wordsTyped++;
                    advanceWord();
                }
            }
            else
            {
                lastIncorrect = character;
                incorrectCharacters++;
            }
        }
        else
        {
            incorrectCharacters++;
        }
        markDirty();
    }

    public void stop()
    {
        if ( running )
        {
            running = false;
            markDirty();
        }

    }

    public void advanceWord()
    {
        int nextWord =  currentWord + 1;
        currentWord = nextWord % currentWordList.size();
        typedText = "";
        markDirty();
    }

    public void update( double deltaTime )
    {
        if ( deltaTime < 0 )
        {
            throw new IllegalArgumentException( "deltaTime must not be negative" );
        }

        if ( screen != Screen.COUNTDOWN
            && screen != Screen.GO_SCREEN
            && screen != Screen.TYPING )
        {
            return;
        }

        countDown -= deltaTime;
        if ( screen == Screen.COUNTDOWN )
        {
            if ( countDown <= 0 )
            {
                countDown = .5;
                screen = Screen.GO_SCREEN;
            }
        }
        if ( screen == Screen.GO_SCREEN )
        {
            if ( countDown <= 0 )
            {
                countDown = 15;
                screen = Screen.TYPING;
            }
        }
        if ( screen == Screen.TYPING )
        {
            if ( countDown <= 0 )
            {
                countDown = 0;
                screen = Screen.RESULTS;
                saveHighScore();
            }
        }
        markDirty();
    }

    public void endGeneration()
    {
        if ( dirty )
        {
            generation++;
            dirty = false;
        }
    }

    private List<String> wordsForDifficulty()
    {
        List<String> result =  switch (difficulty)
        {
            case EASY -> EASY_WORDS;
            case MEDIUM -> MEDIUM_WORDS;
            case HARD -> HARD_WORDS;
        };

        Collections.shuffle(result);
        return result;
    }

    private void saveHighScore()
    {
        HighScore previous = highScores.get( difficulty );
        double accuracy = getAccuracy();
        if ( wordsTyped == 0
            || wordsTyped < previous.wordsTyped()
            || (wordsTyped == previous.wordsTyped() && accuracy <= previous.accuracy()) )
        {
            return;
        }

        highScores.put( difficulty, new HighScore( wordsTyped, accuracy ) );
        highScorePreferences.putInt( highScoreKey( difficulty ), wordsTyped );
        highScorePreferences.putDouble( highScoreAccuracyKey( difficulty ), accuracy );
        try
        {
            highScorePreferences.flush();
        }
        catch (BackingStoreException exception)
        {
            throw new IllegalStateException( "Unable to save high scores", exception );
        }
    }

    private String highScoreKey( Difficulty difficulty )
    { return HIGH_SCORE_KEY_PREFIX + difficulty.name(); }

    private String highScoreAccuracyKey( Difficulty difficulty )
    { return highScoreKey( difficulty ) + ".accuracy"; }

    private void markDirty()
    { dirty = true; }

    private static List<String> getFileWords(
        String filePath,
        List<String> fallback )
    {
        List<String> words;

        try
        {
            words = Files.readAllLines( Path.of( filePath ) )
                .stream()
                .map( String::strip )
                .filter( word -> !word.isEmpty() )
                .distinct()
                .toList();
        }
        catch ( IOException | SecurityException exception )
        {
            words = fallback;
        }

        return new ArrayList<>( words.isEmpty() ? fallback : words );
    }
}
