package project3.group23.typetest;

import java.util.List;
import java.util.Objects;

public class State
{
    private static final List<String> MAIN_MENU_OPTIONS = List.of( "Start", "Quit" );
    private static final List<String> DIFFICULTY_OPTIONS = List.of( "Easy", "Medium", "Hard" );
    private static final List<String> EASY_WORDS = List.of( "apple", "house", "river", "table" );
    private static final List<String> MEDIUM_WORDS = List.of( "keyboard", "computer", "practice", "language" );
    private static final List<String> HARD_WORDS = List
        .of( "polymorphism", "synchronization", "implementation", "characterization" );

    private long generation;
    private boolean dirty;
    private boolean running;
    private Screen screen;
    private int selectedOption;
    private Difficulty difficulty;
    private String currentWord;
    private String typedText;
    private char lastIncorrect;
    private int correctCharacters;
    private int incorrectCharacters;
    private int wordsTyped;
    private double countDown;

    public State()
    {
        generation = 0;
        dirty = false;
        running = true;
        screen = Screen.MAIN_MENU;
        selectedOption = 0;
        difficulty = Difficulty.EASY;
        currentWord = EASY_WORDS.getFirst();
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
    { return currentWord; }

    public String getTypedText()
    { return typedText; }

    public int getCorrectCharacters()
    { return correctCharacters; }

    public int getIncorrectCharacters()
    { return incorrectCharacters; }

    public int getWordsTyped()
    { return wordsTyped; }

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
                currentWord = wordsForDifficulty().getFirst();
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
        List<String> words = wordsForDifficulty();
        int nextWord = words.indexOf( currentWord ) + 1;
        currentWord = words.get( nextWord % words.size() );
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
        return switch (difficulty)
        {
            case EASY -> EASY_WORDS;
            case MEDIUM -> MEDIUM_WORDS;
            case HARD -> HARD_WORDS;
        };
    }

    private void markDirty()
    { dirty = true; }
}
