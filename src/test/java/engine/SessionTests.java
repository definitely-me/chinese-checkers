package engine;

import domain.Board;
import domain.Cell;
import domain.Players;
import exception.SessionException;
import exception.SessionExceptionReasons;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

class SessionTests {

    private static final int RADIUS = 1;

    private static AvailablePath firstAvailableMove(Session session) {
        return session.getSnapshot().getAvailablePaths().stream()
                .filter(p -> !p.targets().isEmpty())
                .findFirst()
                .orElseThrow();
    }

    @Test
    void testStartCycleRunsBotAndStopsOnHumanTurn() {
        AtomicInteger callbacks = new AtomicInteger();
        Session session = new Session(
                new Config(2, RADIUS, List.of(BotIntelligence.POTATO)),
                s -> callbacks.incrementAndGet());

        AvailablePath p1Move = firstAvailableMove(session);
        Cell p1Trg = p1Move.targets().iterator().next();
        Assertions.assertEquals(Optional.empty(), session.move(p1Move.cell(), p1Trg));
        Assertions.assertEquals(1, callbacks.get());
        Assertions.assertEquals(Players.PLAYER_2, session.getSnapshot().getCurrentPlayer());

        Assertions.assertEquals(Optional.empty(), session.startCycle());
        Assertions.assertEquals(2, callbacks.get());
        Assertions.assertEquals(Players.PLAYER_1, session.getSnapshot().getCurrentPlayer());
    }

    @Test
    void testStartCycleReturnsEarlyWhenWinnerAlreadySet() {
        List<Set<Cell>> rays = Board.getRays(RADIUS);
        Set<Cell> ray0 = rays.get(0);
        Set<Cell> ray3 = rays.get(3);
        Map<Players, PlayerSetup> playerSetups = Map.of(
                Players.PLAYER_1, new PlayerSetup(ray0, ray3),
                Players.PLAYER_2, new PlayerSetup(ray3, ray0)
        );
        Board board = new Board(RADIUS, Map.of(
                Players.PLAYER_1, ray3,
                Players.PLAYER_2, ray0
        ));
        Map<Players, Bot> bots = Map.of(
                Players.PLAYER_1, new Bot(BotIntelligence.POTATO, Players.PLAYER_1),
                Players.PLAYER_2, new Bot(BotIntelligence.POTATO, Players.PLAYER_2)
        );
        Setup setup = new Setup(playerSetups, board, List.of(Players.PLAYER_1, Players.PLAYER_2), 0, bots, Players.PLAYER_1);
        AtomicInteger callbacks = new AtomicInteger();
        Session session = new Session(setup, s -> callbacks.incrementAndGet());

        Assertions.assertEquals(Optional.of(Players.PLAYER_1), session.startCycle());
        Assertions.assertEquals(0, callbacks.get());
    }

    @Test
    void testMoveCallbackFailureThrowsSessionException() {
        Session session = new Session(new Config(2, RADIUS), s -> {
            throw new RuntimeException("boom");
        });
        AvailablePath p1Move = firstAvailableMove(session);
        Cell p1Trg = p1Move.targets().iterator().next();

        SessionException ex = Assertions.assertThrows(
                SessionException.class, () -> session.move(p1Move.cell(), p1Trg));
        Assertions.assertEquals(SessionExceptionReasons.CALLBACK_FAILED, ex.getReason());
    }

    @Test
    void testStartCycleCallbackFailureThrowsSessionException() {
        Session session = new Session(
                new Config(2, RADIUS, List.of(BotIntelligence.POTATO, BotIntelligence.POTATO)),
                s -> {
                    throw new RuntimeException("boom");
                });

        SessionException ex = Assertions.assertThrows(SessionException.class, session::startCycle);
        Assertions.assertEquals(SessionExceptionReasons.CALLBACK_FAILED, ex.getReason());
    }
}
