package com.auction.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.auction.network.dto.AuctionUpdateResponse;
import com.auction.network.dto.BidUpdateResponse;
import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.SuccessResponse;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import sun.reflect.ReflectionFactory;

class ClientTest {

    @Test
    void bidUpdateGoesToPushListenerWithoutConsumingPendingRequest() throws Exception {
        Client client = newUnconnectedClient();
        List<Object> pushes = new ArrayList<>();
        AtomicReference<Object> callbackResponse = new AtomicReference<>();
        addPendingRequest(client, callbackResponse);
        client.setResponseListener(pushes::add);

        invokeHandleResponse(client, new BidUpdateResponse(1L, 2L, 3000.0));
        invokeHandleResponse(client, new SuccessResponse("ok"));

        assertEquals(1, pushes.size());
        assertInstanceOf(BidUpdateResponse.class, pushes.get(0));
        assertInstanceOf(SuccessResponse.class, callbackResponse.get());
    }

    @Test
    void auctionUpdateGoesToPushListenerWithoutConsumingPendingRequest() throws Exception {
        Client client = newUnconnectedClient();
        List<Object> pushes = new ArrayList<>();
        AtomicReference<Object> callbackResponse = new AtomicReference<>();
        addPendingRequest(client, callbackResponse);
        client.setResponseListener(pushes::add);

        invokeHandleResponse(client, new AuctionUpdateResponse(1L, "UPDATED"));
        invokeHandleResponse(client, new SuccessResponse("ok"));

        assertEquals(1, pushes.size());
        assertInstanceOf(AuctionUpdateResponse.class, pushes.get(0));
        assertInstanceOf(SuccessResponse.class, callbackResponse.get());
    }

    @Test
    void nextActivePendingRequestSkipsCompletedRequests() throws Exception {
        Client client = newUnconnectedClient();
        Object completedPending = addPendingRequest(client, new AtomicReference<>());
        Object activePending = addPendingRequest(client, new AtomicReference<>());
        setCompleted(completedPending, true);

        Object nextPending = invokeNextActivePendingRequest(client);

        assertTrue(nextPending == activePending);
    }

    @Test
    void pushBetweenTwoPendingRequestsDoesNotShiftResponseCallbacks() throws Exception {
        Client client = newUnconnectedClient();
        List<Object> pushes = new ArrayList<>();
        AtomicReference<Object> firstCallbackResponse = new AtomicReference<>();
        AtomicReference<Object> secondCallbackResponse = new AtomicReference<>();
        addPendingRequest(client, firstCallbackResponse);
        addPendingRequest(client, secondCallbackResponse);
        client.setResponseListener(pushes::add);

        invokeHandleResponse(client, new AuctionUpdateResponse(7L, "UPDATED"));
        invokeHandleResponse(client, new SuccessResponse("first"));
        invokeHandleResponse(client, new BidUpdateResponse(7L, 3L, 1500.0));
        invokeHandleResponse(client, new ErrorResponse("second"));

        assertEquals(2, pushes.size());
        assertInstanceOf(AuctionUpdateResponse.class, pushes.get(0));
        assertInstanceOf(BidUpdateResponse.class, pushes.get(1));
        assertEquals("first", ((SuccessResponse) firstCallbackResponse.get()).message());
        assertEquals("second", ((ErrorResponse) secondCallbackResponse.get()).message());
    }

    @Test
    void lateResponseAfterTimeoutGoesToNextActivePendingRequest() throws Exception {
        Client client = newUnconnectedClient();
        AtomicReference<Object> timedOutCallbackResponse = new AtomicReference<>();
        AtomicReference<Object> activeCallbackResponse = new AtomicReference<>();
        Object timedOutPending = addPendingRequest(client, timedOutCallbackResponse);
        addPendingRequest(client, activeCallbackResponse);
        setCompleted(timedOutPending, true);

        invokeHandleResponse(client, new SuccessResponse("late"));

        assertEquals(null, timedOutCallbackResponse.get());
        assertEquals("late", ((SuccessResponse) activeCallbackResponse.get()).message());
    }

    private static Client newUnconnectedClient() throws Exception {
        ReflectionFactory reflectionFactory = ReflectionFactory.getReflectionFactory();
        Constructor<Object> objectConstructor = Object.class.getDeclaredConstructor();
        @SuppressWarnings("unchecked")
        Constructor<Client> clientConstructor = (Constructor<Client>) reflectionFactory
                .newConstructorForSerialization(Client.class, objectConstructor);
        clientConstructor.setAccessible(true);
        Client client = clientConstructor.newInstance();
        setField(client, "pendingRequests", new ConcurrentLinkedQueue<>());
        return client;
    }

    private static Object addPendingRequest(Client client, AtomicReference<Object> callbackResponse) throws Exception {
        Class<?> pendingClass = Class.forName("com.auction.client.Client$PendingRequest");
        Constructor<?> constructor = pendingClass.getDeclaredConstructor(java.util.function.Consumer.class);
        constructor.setAccessible(true);
        Object pending = constructor.newInstance((java.util.function.Consumer<Object>) callbackResponse::set);

        @SuppressWarnings("unchecked")
        Queue<Object> pendingRequests = (Queue<Object>) getField(client, "pendingRequests");
        pendingRequests.add(pending);
        return pending;
    }

    private static void invokeHandleResponse(Client client, Object response) throws Exception {
        Method method = Client.class.getDeclaredMethod("handleResponse", Object.class);
        method.setAccessible(true);
        method.invoke(client, response);
    }

    private static Object invokeNextActivePendingRequest(Client client) throws Exception {
        Method method = Client.class.getDeclaredMethod("nextActivePendingRequest");
        method.setAccessible(true);
        return method.invoke(client);
    }

    private static void setCompleted(Object pending, boolean value) throws Exception {
        AtomicBoolean completed = (AtomicBoolean) getField(pending, "completed");
        completed.set(value);
    }

    private static Object getField(Object target, String fieldName) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        return field.get(target);
    }

    private static void setField(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
