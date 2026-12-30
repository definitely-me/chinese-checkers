package app;

import com.fasterxml.jackson.databind.exc.ValueInstantiationException;
import domain.Move;
import domain.Players;
import engine.Config;
import engine.Session;
import engine.Snapshot;
import exception.*;
import io.javalin.Javalin;
import io.javalin.http.Handler;
import io.javalin.http.staticfiles.Location;
import io.javalin.websocket.WsConnectContext;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

public class Service {

    private static final AtomicBoolean lock = new AtomicBoolean(false);
    private static volatile Session session;
    private static volatile WsConnectContext wsConnectContext;

    public static void main(String[] args) {

        Javalin.create(config -> {
                    config.staticFiles.add("/public", Location.CLASSPATH);

                    config.routes.ws("/game", c -> {
                        c.onConnect(context -> {
                            wsConnectContext = context;
                            if (session != null) {
                                wsConnectContext.send(session.getSnapshot());
                            }
                            context.enableAutomaticPings();
                        });

                        c.onClose(context -> {
                            wsConnectContext = null;
                        });
                    });

                    config.routes.get("/health", ctx -> {
                        ctx.status(200).json(Map.of("status", "UP"));
                    });

                    config.routes.post(
                            "/start/config",
                            withBots(withLock(
                                    ctx -> {
                                        Config gameConfig = ctx.bodyAsClass(Config.class);

                                        session = new Session(gameConfig, snapshot -> {
                                            wsConnectContext.send(snapshot);
                                        });

                                        wsConnectContext.send(session.getSnapshot());
                                        ctx.status(200);
                                    },
                                    false)));

                    config.routes.post(
                            "/start/snapshot",
                            withBots(withLock(
                                    ctx -> {
                                        Snapshot snapshot = ctx.bodyAsClass(Snapshot.class);

                                        session = new Session(snapshot, s -> {
                                            wsConnectContext.send(s);
                                        });

                                        wsConnectContext.send(session.getSnapshot());
                                        ctx.status(200);
                                    },
                                    false)));

                    config.routes.post(
                            "/move",
                            withBots(withLock(
                                    ctx -> {
                                        Move move = ctx.bodyAsClass(Move.class);

                                        Optional<Players> winner = session.move(move.src(), move.trg());

                                        ctx.status(200).json(new WinnerResponse(winner.orElse(null)));
                                    },
                                    true)));

                    config.routes.post(
                            "/snapshot",
                            withLock(
                                    ctx -> {
                                        Snapshot snapshot = session.getSnapshot();
                                        ctx.status(200).json(snapshot);
                                    },
                                    true));

                    config.routes.exception(
                            ConfigException.class, (e, ctx) -> ctx.status(400).json(Map.of("error", e.getReason())));

                    config.routes.exception(
                            SnapshotException.class, (e, ctx) -> ctx.status(400).json(Map.of("error", e.getReason())));

                    config.routes.exception(ValueInstantiationException.class, (e, ctx) -> {
                        if (e.getCause() instanceof ReasonableException re) {
                            ctx.status(400).json(Map.of("error", re.getReason()));
                        } else {
                            ctx.status(400).json(Map.of("error", "Invalid request body"));
                        }
                    });

                    config.routes.exception(
                            EngineException.class, (e, ctx) -> ctx.status(400).json(Map.of("error", e.getReason())));

                    config.routes.exception(
                            ServiceException.class, (e, ctx) -> ctx.status(409).json(Map.of("error", e.getReason())));

                    config.routes.exception(
                            SessionException.class, (e, ctx) -> ctx.status(502).json(Map.of("error", e.getReason())));
                })
                .start(8080);
    }

    private static Handler withLock(Handler handler, boolean ifCheckSession) {
        return ctx -> {
            if (wsConnectContext == null) {
                throw new ServiceException(ServiceExceptionReasons.WEBSOCKET_NOT_CONNECTED, "");
            }
            if (session == null && ifCheckSession) {
                throw new ServiceException(ServiceExceptionReasons.SESSION_NOT_STARTED, "");
            }
            if (!lock.compareAndSet(false, true)) {
                throw new ServiceException(ServiceExceptionReasons.STILL_IN_BOT_CYCLE, "");
            }

            try {
                handler.handle(ctx);
            } finally {
                lock.set(false);
            }
        };
    }

    private static Handler withBots(Handler handler) {
        return ctx -> {
            handler.handle(ctx);
            startBotsCycle();
        };
    }

    private static void startBotsCycle() {
        Objects.requireNonNull(wsConnectContext);
        if (session == null) {
            wsConnectContext.send(Map.of("error", ServiceExceptionReasons.SESSION_NOT_STARTED));
            return;
        }
        if (lock.compareAndSet(false, true)) {
            try {
                Optional<Players> winner = session.startCycle();
                winner.ifPresent(players -> wsConnectContext.send(new WinnerResponse(players)));
            } finally {
                lock.set(false);
            }
        }
    }

    private record WinnerResponse(Players winner) {}
}
