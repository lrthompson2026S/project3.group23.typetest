
package project3.group23.typetest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

public class StateTest extends BaseTest
{
    public void testInitial()
    {
        State state = new State();

        assertTrue( state.isRunning() );
        assertEquals( Screen.MAIN_MENU, state.getScreen() );
        assertEquals( 0, state.getSelectedOption() );
        assertEquals( Difficulty.EASY, state.getDifficulty() );
        assertFalse( state.getCurrentWord().isEmpty() );
        assertEquals( "", state.getTypedText() );
        assertEquals( 0, state.getGeneration() );
    }

    public void testSelection()
    {
        State state = new State();

        state.moveSelection( -1 );
        assertEquals( 1, state.getSelectedOption() );

        state.moveSelection( 1 );
        assertEquals( 0, state.getSelectedOption() );
    }

    public void testStart()
    {
        State state = new State();

        state.confirm();

        assertEquals( Screen.DIFFICULTY_MENU, state.getScreen() );
        assertEquals( 0, state.getSelectedOption() );
        assertEquals( 3, state.getMenuOptions().size() );
    }

    public void testDifficulty()
    {
        State state = new State();

        state.confirm();
        state.moveSelection( 1 );
        state.confirm();

        assertEquals( Difficulty.MEDIUM, state.getDifficulty() );
        assertEquals( Screen.COUNTDOWN, state.getScreen() );
        assertEquals( 3.0, state.getCountDown(), 0.000001 );
        assertEquals( 0, state.getSelectedOption() );
    }

    public void testCountdown()
    {
        State state = new State();

        state.confirm();
        state.confirm();

        state.update( 3.0 );

        assertEquals( Screen.GO_SCREEN, state.getScreen() );
        assertEquals( 0.5, state.getCountDown(), 0.000001 );

        state.update( 0.5 );

        assertEquals( Screen.TYPING, state.getScreen() );
        assertEquals( 15.0, state.getCountDown(), 0.000001 );

        state.update( 15.0 );

        assertEquals( Screen.RESULTS, state.getScreen() );
        assertEquals( 0.0, state.getCountDown(), 0.000001 );
    }

    public void testTyping()
    {
        State state = new State();

        char expected = state.getCurrentWord().charAt( 0 );

        state.type( incorrectCharacter( expected ) );
        state.type( expected );

        assertEquals(
            String.valueOf( expected ),
            state.getTypedText() );
        assertEquals( 1, state.getCorrectCharacters() );
        assertEquals( 1, state.getIncorrectCharacters() );
        assertEquals( 50.0, state.getAccuracy(), 0.000001 );
    }

    public void testCompleteWord()
    {
        State state = new State();

        String word = state.getCurrentWord();

        for (char character : word.toCharArray())
        {
            state.type( character );
        }

        assertFalse( state.getCurrentWord().isEmpty() );
        assertEquals( "", state.getTypedText() );
        assertEquals( 1, state.getWordsTyped() );
        assertEquals(
            word.length(),
            state.getCorrectCharacters() );
    }

    public void testBack()
    {
        State state = new State();

        state.confirm();
        state.confirm();
        state.back();

        assertEquals( Screen.MAIN_MENU, state.getScreen() );
        assertEquals( 0, state.getSelectedOption() );
        assertEquals( 0.0, state.getCountDown(), 0.000001 );
    }

    public void testGeneration()
    {
        State state = new State();

        state.endGeneration();
        assertEquals( 0, state.getGeneration() );

        state.moveSelection( 1 );
        state.endGeneration();
        assertEquals( 1, state.getGeneration() );

        state.endGeneration();
        assertEquals( 1, state.getGeneration() );
    }

    public void testIncorrectFeedbackAndRecovery()
    {
        State state = new State();

        char expected = state.getCurrentWord().charAt( 0 );
        char incorrect = incorrectCharacter( expected );

        state.type( incorrect );

        assertEquals( incorrect, state.getLastIncorrect() );
        assertEquals( "", state.getTypedText() );
        assertEquals( 1, state.getIncorrectCharacters() );

        state.type( expected );

        assertEquals( '\0', state.getLastIncorrect() );
        assertEquals(
            String.valueOf( expected ),
            state.getTypedText() );
        assertEquals( 1, state.getCorrectCharacters() );
        assertEquals( 1, state.getIncorrectCharacters() );
    }

    public void testRoundResets()
    {
        State state = new State();

        state.confirm();
        state.confirm();
        state.update( 3.0 );
        state.update( 0.5 );

        char expected = state.getCurrentWord().charAt( 0 );

        state.type( incorrectCharacter( expected ) );
        state.type( expected );

        state.back();
        state.confirm();
        state.confirm();

        assertEquals( "", state.getTypedText() );
        assertEquals( 0, state.getCorrectCharacters() );
        assertEquals( 0, state.getIncorrectCharacters() );
        assertEquals( 0, state.getWordsTyped() );
        assertEquals( 0.0, state.getAccuracy(), 0.000001 );
        assertEquals( '\0', state.getLastIncorrect() );
        assertFalse( state.getCurrentWord().isEmpty() );
        assertEquals( Screen.COUNTDOWN, state.getScreen() );
    }

    public void testNullDifficulty()
    {
        State state = new State();

        try
        {
            state.setDifficulty( null );
            fail( "Expected NullPointerException" );
        }
        catch (NullPointerException exception)
        {
            assertEquals(
                Difficulty.EASY,
                state.getDifficulty() );
        }
    }

    public void testNegativeDeltaTime()
    {
        State state = new State();

        try
        {
            state.update( -1.0 );
            fail( "Expected IllegalArgumentException" );
        }
        catch (IllegalArgumentException exception)
        {
            assertEquals(
                "deltaTime must not be negative",
                exception.getMessage() );
        }
    }

    public void testZeroSelectionDelta()
    {
        State state = new State();

        state.moveSelection( 0 );
        state.endGeneration();

        assertEquals( 0, state.getSelectedOption() );
        assertEquals( 0, state.getGeneration() );
    }

    public void testConfirmIgnoredWhileTyping()
    {
        State state = new State();

        state.confirm();
        state.confirm();
        state.update( 3.0 );
        state.update( 0.5 );

        state.confirm();

        assertEquals( Screen.TYPING, state.getScreen() );
    }

    public void testAdvanceWordWrap()
    {
        State state = new State();

        String first = state.getCurrentWord();
        Set<String> visited = new HashSet<>();

        do
        {
            assertTrue(
                visited.add( state.getCurrentWord() ) );

            state.advanceWord();

            assertTrue( visited.size() <= 10000 );
        } while (!first.equals( state.getCurrentWord() ));

        assertTrue( visited.size() > 1 );
        assertEquals( first, state.getCurrentWord() );
    }

    public void testStopIdempotent()
    {
        State state = new State();

        state.stop();

        assertFalse( state.isRunning() );

        state.endGeneration();

        assertEquals( 1, state.getGeneration() );

        state.stop();
        state.endGeneration();

        assertFalse( state.isRunning() );
        assertEquals( 1, state.getGeneration() );
    }

    public void testDifficultyStartingWords()
    {
        for (Difficulty difficulty : Difficulty.values())
        {
            State state = new State();

            state.setDifficulty( difficulty );
            state.confirm();
            state.confirm();

            assertEquals(
                difficulty,
                state.getDifficulty() );
            assertFalse( state.getCurrentWord().isEmpty() );
            assertEquals(
                Screen.COUNTDOWN,
                state.getScreen() );
        }
    }

    public void testAccuracyAndCompletedWords()
    {
        State state = new State();

        assertEquals( 0.0, state.getAccuracy(), 0.000001 );

        int characters = 0;

        for (int i = 0; i < 2; i++)
        {
            String word = state.getCurrentWord();

            characters += word.length();

            for (char character : word.toCharArray())
            {
                state.type( character );
            }
        }

        state.type(
            incorrectCharacter(
                state.getCurrentWord().charAt( 0 ) ) );

        assertEquals( 2, state.getWordsTyped() );
        assertEquals(
            characters,
            state.getCorrectCharacters() );
        assertEquals( 1, state.getIncorrectCharacters() );

        assertEquals(
            100.0 * characters / (characters + 1),
            state.getAccuracy(),
            0.000001 );
    }

    public void testResultsNavigation()
    {
        State state = new State();

        state.confirm();
        state.confirm();
        state.update( 3.0 );
        state.update( 0.5 );
        state.update( 15.0 );

        assertEquals( Screen.RESULTS, state.getScreen() );

        state.confirm();

        assertEquals( Screen.MAIN_MENU, state.getScreen() );
        assertEquals( 0, state.getSelectedOption() );
    }

    public void testHighScoresArePersistedPerDifficulty()
        throws BackingStoreException
    {
        Preferences preferences = createTestPreferences();

        try
        {
            State state = new State( preferences );

            assertEquals(
                0,
                state.getHighScore( Difficulty.EASY ) );

            finishRoundWithWords(
                state,
                Difficulty.MEDIUM,
                2,
                1 );

            finishRoundWithWords(
                state,
                Difficulty.MEDIUM,
                2 );

            finishRoundWithWords(
                state,
                Difficulty.MEDIUM,
                2,
                1 );

            finishRoundWithWords(
                state,
                Difficulty.MEDIUM,
                1 );

            finishRoundWithWords(
                state,
                Difficulty.EASY,
                1 );

            State reloadedState = new State( preferences );

            assertEquals(
                2,
                reloadedState.getHighScore(
                    Difficulty.MEDIUM ) );

            assertEquals(
                100.0,
                reloadedState.getHighScoreAccuracy(
                    Difficulty.MEDIUM ),
                0.000001 );

            assertEquals(
                1,
                reloadedState.getHighScore(
                    Difficulty.EASY ) );

            assertEquals(
                100.0,
                reloadedState.getHighScoreAccuracy(
                    Difficulty.EASY ),
                0.000001 );

            assertEquals(
                0,
                reloadedState.getHighScore(
                    Difficulty.HARD ) );

            assertEquals(
                0.0,
                reloadedState.getHighScoreAccuracy(
                    Difficulty.HARD ),
                0.000001 );
        }
        finally
        {
            removeTestPreferences( preferences );
        }
    }

    public void testInactiveScreensDoNotAdvanceTimer()
    {
        State state = new State();

        double beforeCD = state.getCountDown();

        state.update( 100.0 );
        state.endGeneration();

        assertEquals( Screen.MAIN_MENU, state.getScreen() );
        assertEquals(
            beforeCD,
            state.getCountDown(),
            0.000001 );
        assertEquals( 0, state.getGeneration() );

        state.confirm();
        state.confirm();
        state.update( 3.0 );
        state.update( 0.5 );
        state.update( 15.0 );

        assertEquals( Screen.RESULTS, state.getScreen() );

        state.endGeneration();

        long generation = state.getGeneration();

        state.update( 100.0 );
        state.endGeneration();

        assertEquals( 0.0, state.getCountDown(), 0.000001 );
        assertEquals( generation, state.getGeneration() );
    }

    public void testBackFromGoScreen()
    {
        State state = new State();

        state.confirm();
        state.confirm();
        state.update( 4.0 );

        assertEquals( Screen.GO_SCREEN, state.getScreen() );

        state.back();

        assertEquals( Screen.MAIN_MENU, state.getScreen() );
        assertEquals( 0.0, state.getCountDown(), 0.000001 );
    }

    // --------------------------------------------------
    // Word file tests
    // --------------------------------------------------

    public void testLoadWordFile() throws IOException
    {
        Path file = Files.createTempFile( "words", ".txt" );

        try
        {
            Files.writeString( file, "cat\ndog\nbird\n" );

            assertEquals(
                List.of( "cat", "dog", "bird" ),
                State.getFileWords(
                    file.toString(),
                    List.of( "fallback" ) ) );
        }
        finally
        {
            Files.deleteIfExists( file );
        }
    }

    public void testMissingWordFile() throws IOException
    {
        Path file = Files.createTempFile( "words", ".txt" );

        Files.delete( file );

        List<String> fallback = List.of( "cat", "dog" );

        assertEquals(
            fallback,
            State.getFileWords(
                file.toString(),
                fallback ) );
    }

    public void testEmptyWordFile() throws IOException
    {
        Path file = Files.createTempFile( "words", ".txt" );

        try
        {
            List<String> fallback = List.of( "cat", "dog" );

            assertEquals(
                fallback,
                State.getFileWords(
                    file.toString(),
                    fallback ) );
        }
        finally
        {
            Files.deleteIfExists( file );
        }
    }

    public void testWhitespaceOnlyWordFile() throws IOException
    {
        Path file = Files.createTempFile( "words", ".txt" );

        try
        {
            Files.writeString( file, "   \n\t\n  \r\n" );

            List<String> fallback = List.of( "cat", "dog" );

            assertEquals(
                fallback,
                State.getFileWords(
                    file.toString(),
                    fallback ) );
        }
        finally
        {
            Files.deleteIfExists( file );
        }
    }

    public void testWordFileFiltering() throws IOException
    {
        Path file = Files.createTempFile( "words", ".txt" );

        try
        {
            Files.writeString(
                file,
                " cat \n\n dog\ncat\n   \nbird\n" );

            assertEquals(
                List.of( "cat", "dog", "bird" ),
                State.getFileWords(
                    file.toString(),
                    List.of( "fallback" ) ) );
        }
        finally
        {
            Files.deleteIfExists( file );
        }
    }

    public void testWordFilePreservesSpaces() throws IOException
    {
        Path file = Files.createTempFile( "words", ".txt" );

        try
        {
            Files.writeString(
                file,
                "hello world\nsome text\n" );

            assertEquals(
                List.of( "hello world", "some text" ),
                State.getFileWords(
                    file.toString(),
                    List.of( "fallback" ) ) );
        }
        finally
        {
            Files.deleteIfExists( file );
        }
    }

    public void testWindowsLineEndings() throws IOException
    {
        Path file = Files.createTempFile( "words", ".txt" );

        try
        {
            Files.writeString(
                file,
                "cat\r\ndog\r\nbird\r\n" );

            assertEquals(
                List.of( "cat", "dog", "bird" ),
                State.getFileWords(
                    file.toString(),
                    List.of( "fallback" ) ) );
        }
        finally
        {
            Files.deleteIfExists( file );
        }
    }

    public void testCorruptedWordFile() throws IOException
    {
        Path file = Files.createTempFile( "words", ".txt" );

        try
        {
            Files.write(
                file,
                new byte[]{
                        (byte) 0xC3,
                        (byte) 0x28
                } );

            List<String> fallback = List.of( "cat", "dog" );

            assertEquals(
                fallback,
                State.getFileWords(
                    file.toString(),
                    fallback ) );
        }
        finally
        {
            Files.deleteIfExists( file );
        }
    }

    public void testFallbackIsMutable() throws IOException
    {
        Path file = Files.createTempFile( "words", ".txt" );

        Files.delete( file );

        List<String> fallback = List.of( "cat", "dog" );

        List<String> result = State.getFileWords(
            file.toString(),
            fallback );

        result.add( "bird" );

        assertEquals( 3, result.size() );
        assertEquals( 2, fallback.size() );
    }

    public void testLoadedListIsMutable() throws IOException
    {
        Path file = Files.createTempFile( "words", ".txt" );

        try
        {
            Files.writeString( file, "cat\ndog\n" );

            List<String> result = State.getFileWords(
                file.toString(),
                List.of( "fallback" ) );

            result.add( "bird" );

            assertEquals(
                List.of( "cat", "dog", "bird" ),
                result );
        }
        finally
        {
            Files.deleteIfExists( file );
        }
    }

    public void testIndependentWordLists()
    {
        State first = new State();

        String original = first.getCurrentWord();

        for (int i = 0; i < 10; i++)
        {
            new State();

            assertEquals(
                original,
                first.getCurrentWord() );
        }
    }

    // --------------------------------------------------
    // Additional high score tests
    // --------------------------------------------------

    public void testHighScorePrioritizesWords()
        throws BackingStoreException
    {
        Preferences preferences = createTestPreferences();

        try
        {
            State state = new State( preferences );

            finishRoundWithWords(
                state,
                Difficulty.EASY,
                1 );

            assertEquals(
                1,
                state.getHighScore( Difficulty.EASY ) );

            assertEquals(
                100.0,
                state.getHighScoreAccuracy( Difficulty.EASY ),
                0.000001 );

            finishRoundWithWords(
                state,
                Difficulty.EASY,
                2,
                1 );

            assertEquals(
                2,
                state.getHighScore( Difficulty.EASY ) );

            assertTrue(
                state.getHighScoreAccuracy(
                    Difficulty.EASY ) < 100.0 );
        }
        finally
        {
            removeTestPreferences( preferences );
        }
    }

    public void testZeroWordsHighScore()
        throws BackingStoreException
    {
        Preferences preferences = createTestPreferences();

        try
        {
            State state = new State( preferences );

            finishRoundWithWords(
                state,
                Difficulty.EASY,
                0 );

            assertEquals(
                0,
                state.getHighScore( Difficulty.EASY ) );

            assertNull(
                preferences.get(
                    "highScore.EASY",
                    null ) );

            assertNull(
                preferences.get(
                    "highScore.EASY.accuracy",
                    null ) );
        }
        finally
        {
            removeTestPreferences( preferences );
        }
    }

    public void testEqualHighScore()
        throws BackingStoreException
    {
        Preferences preferences = createTestPreferences();

        try
        {
            State state = new State( preferences );

            finishRoundWithWords(
                state,
                Difficulty.EASY,
                2 );

            finishRoundWithWords(
                state,
                Difficulty.EASY,
                2 );

            assertEquals(
                2,
                state.getHighScore( Difficulty.EASY ) );

            assertEquals(
                100.0,
                state.getHighScoreAccuracy( Difficulty.EASY ),
                0.000001 );
        }
        finally
        {
            removeTestPreferences( preferences );
        }
    }

    public void testInvalidStoredHighScore()
        throws BackingStoreException
    {
        Preferences preferences = createTestPreferences();

        try
        {
            preferences.put(
                "highScore.EASY",
                "invalid" );

            preferences.put(
                "highScore.EASY.accuracy",
                "invalid" );

            State state = new State( preferences );

            assertEquals(
                0,
                state.getHighScore( Difficulty.EASY ) );

            assertEquals(
                0.0,
                state.getHighScoreAccuracy( Difficulty.EASY ),
                0.000001 );
        }
        finally
        {
            removeTestPreferences( preferences );
        }
    }

    public void testAbandonedRoundDoesNotSaveHighScore()
        throws BackingStoreException
    {
        Preferences preferences = createTestPreferences();

        try
        {
            State state = new State( preferences );

            state.confirm();
            state.confirm();
            state.update( 3.0 );
            state.update( 0.5 );

            typeCurrentWord( state );

            assertEquals( 1, state.getWordsTyped() );

            state.back();

            assertEquals(
                Screen.MAIN_MENU,
                state.getScreen() );

            assertEquals(
                0,
                state.getHighScore( Difficulty.EASY ) );

            assertNull(
                preferences.get(
                    "highScore.EASY",
                    null ) );
        }
        finally
        {
            removeTestPreferences( preferences );
        }
    }

    // --------------------------------------------------
    // Additional navigation tests
    // --------------------------------------------------

    public void testQuitFromMainMenu()
    {
        State state = new State();

        state.moveSelection( 1 );
        state.confirm();

        assertFalse( state.isRunning() );
    }

    public void testBackFromDifficultyMenu()
    {
        State state = new State();

        state.confirm();
        state.back();

        assertEquals( Screen.MAIN_MENU, state.getScreen() );
        assertEquals( 0, state.getSelectedOption() );
    }

    public void testBackFromMainMenu()
    {
        State state = new State();

        state.back();
        state.endGeneration();

        assertEquals( Screen.MAIN_MENU, state.getScreen() );
        assertEquals( 0, state.getGeneration() );
        assertTrue( state.isRunning() );
    }

    public void testBackFromTypingScreen()
    {
        State state = new State();

        state.confirm();
        state.confirm();
        state.update( 3.0 );
        state.update( 0.5 );

        assertEquals( Screen.TYPING, state.getScreen() );

        state.back();

        assertEquals( Screen.MAIN_MENU, state.getScreen() );
        assertEquals( 0, state.getSelectedOption() );
        assertEquals( 0.0, state.getCountDown(), 0.000001 );
    }

    public void testBackFromResultsScreen()
    {
        State state = new State();

        state.confirm();
        state.confirm();
        state.update( 3.0 );
        state.update( 0.5 );
        state.update( 15.0 );

        assertEquals( Screen.RESULTS, state.getScreen() );

        state.back();

        assertEquals( Screen.MAIN_MENU, state.getScreen() );
        assertEquals( 0, state.getSelectedOption() );
        assertEquals( 0.0, state.getCountDown(), 0.000001 );
    }

    public void testConfirmIgnoredDuringCountdown()
    {
        State state = new State();

        state.confirm();
        state.confirm();

        state.confirm();

        assertEquals( Screen.COUNTDOWN, state.getScreen() );
        assertEquals( 3.0, state.getCountDown(), 0.000001 );
    }

    public void testConfirmIgnoredDuringGoScreen()
    {
        State state = new State();

        state.confirm();
        state.confirm();
        state.update( 3.0 );

        state.confirm();

        assertEquals( Screen.GO_SCREEN, state.getScreen() );
        assertEquals( 0.5, state.getCountDown(), 0.000001 );
    }

    public void testPartialCountdown()
    {
        State state = new State();

        state.confirm();
        state.confirm();

        state.update( 1.0 );

        assertEquals( Screen.COUNTDOWN, state.getScreen() );
        assertEquals( 2.0, state.getCountDown(), 0.000001 );

        state.update( 2.0 );
        state.update( 0.25 );

        assertEquals( Screen.GO_SCREEN, state.getScreen() );
        assertEquals( 0.25, state.getCountDown(), 0.000001 );

        state.update( 0.25 );
        state.update( 5.0 );

        assertEquals( Screen.TYPING, state.getScreen() );
        assertEquals( 10.0, state.getCountDown(), 0.000001 );
    }

    // --------------------------------------------------
    // Helper methods
    // --------------------------------------------------

    private char incorrectCharacter( char expected )
    { return expected == 'x' ? 'y' : 'x'; }

    private void typeCurrentWord( State state )
    {
        String word = state.getCurrentWord();

        for (char character : word.toCharArray())
        {
            state.type( character );
        }
    }

    private Preferences createTestPreferences()
    { return Preferences
        .userNodeForPackage( StateTest.class )
        .node( "high-score-test-" + UUID.randomUUID() ); }

    private void removeTestPreferences(
        Preferences preferences )
        throws BackingStoreException
    {
        Preferences parent = preferences.parent();

        preferences.removeNode();
        parent.flush();
    }

    private void finishRoundWithWords(
        State state,
        Difficulty difficulty,
        int words )
    { finishRoundWithWords(
        state,
        difficulty,
        words,
        0 ); }

    private void finishRoundWithWords(
        State state,
        Difficulty difficulty,
        int words,
        int errors )
    {
        state.setDifficulty( difficulty );

        if ( state.getScreen() == Screen.RESULTS )
        {
            state.confirm();
        }

        state.confirm();
        state.confirm();
        state.update( 3.0 );
        state.update( 0.5 );

        for (int i = 0; i < errors; i++)
        {
            state.type(
                incorrectCharacter(
                    state.getCurrentWord().charAt( 0 ) ) );
        }

        for (int i = 0; i < words; i++)
        {
            typeCurrentWord( state );
        }

        state.update( 15.0 );

        assertEquals( Screen.RESULTS, state.getScreen() );
    }
}
