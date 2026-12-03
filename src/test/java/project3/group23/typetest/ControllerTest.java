
package project3.group23.typetest;

public class ControllerTest extends BaseTest
{
    public void testInvalidMenuInput()
    {
        State state = new State();
        Controller controller = new Controller( state );
        Queue<Action> actions = new Queue<>();

        actions.enqueue( new Action( Action.Type.CHARACTER, 'x' ) );
        actions.enqueue( new Action( Action.Type.OTHER ) );

        controller.process( actions );

        assertEquals( Screen.MAIN_MENU, state.getScreen() );
        assertEquals( "", state.getTypedText() );
        assertEquals( 0, state.getIncorrectCharacters() );
        assertTrue( actions.isEmpty() );
    }

    public void testBackspaceIgnoredDuringTyping()
    {
        State state = new State();
        state.confirm();
        state.confirm();
        state.update( 3.0 );
        state.update( 0.5 );

        Controller controller = new Controller( state );
        Queue<Action> actions = new Queue<>();

        char expected = state.getCurrentWord().charAt( 0 );

        actions.enqueue(
            new Action( Action.Type.CHARACTER, expected ) );
        actions.enqueue(
            new Action( Action.Type.BACKSPACE ) );

        controller.process( actions );

        assertEquals(
            String.valueOf( expected ),
            state.getTypedText() );
        assertEquals( 1, state.getCorrectCharacters() );
        assertEquals( 0, state.getIncorrectCharacters() );
        assertTrue( actions.isEmpty() );
    }

    public void testUnsupportedCharacterIgnored()
    {
        State state = new State();
        state.confirm();
        state.confirm();
        state.update( 3.0 );
        state.update( 0.5 );

        Controller controller = new Controller( state );
        Queue<Action> actions = new Queue<>();

        actions.enqueue(
            new Action( Action.Type.CHARACTER, 0x1F600 ) );

        controller.process( actions );

        assertEquals( "", state.getTypedText() );
        assertEquals( 0, state.getIncorrectCharacters() );
        assertEquals( 0, state.getCorrectCharacters() );
        assertTrue( actions.isEmpty() );
    }

    public void testControllerGameplay()
    {
        State state = new State();
        Controller controller = new Controller( state );
        Queue<Action> actions = new Queue<>();

        actions.enqueue( new Action( Action.Type.ENTER ) );
        controller.process( actions );

        assertEquals( Screen.DIFFICULTY_MENU, state.getScreen() );

        actions.enqueue( new Action( Action.Type.ENTER ) );
        controller.process( actions );

        assertEquals( Screen.COUNTDOWN, state.getScreen() );

        state.update( 3.0 );
        state.update( 0.5 );

        char expected = state.getCurrentWord().charAt( 0 );
        char incorrect = expected == 'x' ? 'y' : 'x';

        actions.enqueue(
            new Action( Action.Type.CHARACTER, incorrect ) );
        actions.enqueue(
            new Action( Action.Type.CHARACTER, expected ) );

        controller.process( actions );

        assertEquals(
            String.valueOf( expected ),
            state.getTypedText() );
        assertEquals( 1, state.getIncorrectCharacters() );
        assertEquals( 1, state.getCorrectCharacters() );
        assertEquals( '\0', state.getLastIncorrect() );
        assertTrue( actions.isEmpty() );
    }
}
