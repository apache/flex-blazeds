/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package flex.messaging.client;

import java.util.List;

import flex.messaging.MessageBroker;
import flex.messaging.MessageClient;
import flex.messaging.messages.Message;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

/**
 * Unit tests for registering and closing a FlexClient's EndpointPushHandlers.
 */
public class FlexClientPushHandlerTest {

    private FlexClient client;

    @Before
    public void setUp() throws Exception {
        MessageBroker broker = new MessageBroker(false);
        broker.initThreadLocals();
        client = new FlexClientManager(broker).createFlexClient("client");
    }

    /**
     * Unregistering a handler from an endpoint with no handler is a no-op.
     */
    @Test
    public void unregisteringFromAnEndpointWithoutAHandlerIsANoOp() {
        client.registerEndpointPushHandler(new SelfUnregisteringHandler("a"), "a");

        client.unregisterEndpointPushHandler(new SelfUnregisteringHandler("b"), "b");
    }

    /**
     * Unregistering leaves another handler's registration alone.
     */
    @Test
    public void unregisteringKeepsAnotherHandlersRegistration() {
        SelfUnregisteringHandler registered = new SelfUnregisteringHandler("a");
        client.registerEndpointPushHandler(registered, "a");

        client.unregisterEndpointPushHandler(new SelfUnregisteringHandler("a"), "a");

        Assert.assertSame(registered, client.getEndpointPushHandler("a"));
    }

    /**
     * Invalidating closes every handler, even when handlers unregister themselves as they close.
     */
    @Test
    public void invalidatingClosesHandlersThatUnregisterThemselves() {
        SelfUnregisteringHandler first = new SelfUnregisteringHandler("a");
        SelfUnregisteringHandler second = new SelfUnregisteringHandler("b");
        client.registerEndpointPushHandler(first, "a");
        client.registerEndpointPushHandler(second, "b");

        client.invalidate();

        Assert.assertTrue(first.closed);
        Assert.assertTrue(second.closed);
        Assert.assertFalse(client.isValid());
    }

    /**
     * A handler that unregisters itself when closed, as WebSocket and streaming handlers do.
     */
    private final class SelfUnregisteringHandler implements EndpointPushHandler {

        private final String endpointId;

        boolean closed;

        SelfUnregisteringHandler(String endpointId) {
            this.endpointId = endpointId;
        }

        @Override
        public void close() {
            close(false);
        }

        @Override
        public void close(boolean disconnectChannel) {
            this.closed = true;
            client.unregisterEndpointPushHandler(this, this.endpointId);
        }

        @Override
        public void pushMessages(List<Message> messagesToPush) {
        }

        @Override
        public void registerMessageClient(MessageClient messageClient) {
        }

        @Override
        public void unregisterMessageClient(MessageClient messageClient) {
        }
    }
}
