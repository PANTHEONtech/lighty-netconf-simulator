/*
 * Copyright (c) 2026 PANTHEON.tech, s.r.o. and others.  All rights reserved.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License v1.0 which accompanies this distribution,
 * and is available at http://www.eclipse.org/legal/epl-v10.html
 */
package io.lighty.netconf.device.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.opendaylight.yang.gen.v1.urn.ietf.params.xml.ns.yang.ietf.subscribed.notifications.rev190909.EstablishSubscription;
import org.opendaylight.yang.gen.v1.urn.ietf.params.xml.ns.yang.ietf.subscribed.notifications.rev190909.SubscriptionStarted;
import org.opendaylight.yangtools.binding.runtime.spi.BindingRuntimeHelpers;
import org.opendaylight.yangtools.yang.common.QName;
import org.opendaylight.yangtools.yang.model.api.EffectiveModelContext;
import org.opendaylight.yangtools.yang.model.api.NotificationDefinition;
import org.opendaylight.yangtools.yang.model.api.RpcDefinition;
import org.opendaylight.yangtools.yang.test.util.YangParserTestUtils;

class ModelUtilsTest {
    private static final String AMBIGUOUS_NAMESPACE = "urn:test:ambiguous";

    private static EffectiveModelContext effectiveModelContext;
    private static EffectiveModelContext ambiguousContext;

    @BeforeAll
    static void setUp() {
        effectiveModelContext = BindingRuntimeHelpers.createEffectiveModel(EstablishSubscription.class);
        ambiguousContext = YangParserTestUtils.parseYang(
            ambiguousModule(AMBIGUOUS_NAMESPACE, "2020-01-01"), ambiguousModule(AMBIGUOUS_NAMESPACE, "2021-01-01"));
    }

    @Test
    void testLoadRpc() {
        final Optional<? extends RpcDefinition> loadedRpc =
            ModelUtils.loadRpc(effectiveModelContext, EstablishSubscription.QNAME);
        assertTrue(loadedRpc.isPresent());
        assertEquals(EstablishSubscription.QNAME, loadedRpc.orElseThrow().getQName());
    }

    @Test
    void testLoadRpcWithoutRevision() {
        final QName noRevision = QName.create(EstablishSubscription.QNAME.getNamespace().toString(),
            EstablishSubscription.QNAME.getLocalName());
        assertTrue(ModelUtils.loadRpc(effectiveModelContext, noRevision).isPresent());
    }

    @Test
    void testLoadNotification() {
        final Optional<? extends NotificationDefinition> loadedNotification =
            ModelUtils.loadNotification(effectiveModelContext, SubscriptionStarted.QNAME);
        assertTrue(loadedNotification.isPresent());
        assertEquals(SubscriptionStarted.QNAME, loadedNotification.orElseThrow().getQName());
    }

    @Test
    void testLoadMissing() {
        final QName missing = QName.create(EstablishSubscription.QNAME, "non-existent");
        assertTrue(ModelUtils.loadRpc(effectiveModelContext, missing).isEmpty());
        assertTrue(ModelUtils.loadNotification(effectiveModelContext, missing).isEmpty());
    }

    @Test
    void testLoadRpcAmbiguousNamespace() {
        // no revision: namespace matches two modules, so the lookup is ambiguous and must be empty
        final QName ambiguousQName = QName.create(AMBIGUOUS_NAMESPACE, "test-rpc");
        assertTrue(ModelUtils.loadRpc(ambiguousContext, ambiguousQName).isEmpty());

        // with revision: exactly one module matches, so the same RPC must be found
        final QName unambiguousQName = QName.create(AMBIGUOUS_NAMESPACE, "2021-01-01", "test-rpc");
        final Optional<? extends RpcDefinition> loadedRpc = ModelUtils.loadRpc(ambiguousContext, unambiguousQName);
        assertTrue(loadedRpc.isPresent());
        assertEquals(unambiguousQName, loadedRpc.orElseThrow().getQName());
    }

    @Test
    void testLoadNotificationAmbiguousNamespace() {
        // no revision: namespace matches two modules, so the lookup is ambiguous and must be empty
        final QName ambiguousQName = QName.create(AMBIGUOUS_NAMESPACE, "test-notification");
        assertTrue(ModelUtils.loadNotification(ambiguousContext, ambiguousQName).isEmpty());

        // with revision: exactly one module matches, so the same notification must be found
        final QName unambiguousQName = QName.create(AMBIGUOUS_NAMESPACE, "2021-01-01", "test-notification");
        final Optional<? extends NotificationDefinition> loadedNotification =
            ModelUtils.loadNotification(ambiguousContext, unambiguousQName);
        assertTrue(loadedNotification.isPresent());
        assertEquals(unambiguousQName, loadedNotification.orElseThrow().getQName());
    }

    private static String ambiguousModule(final String namespace, final String revision) {
        return """
            module ambiguous {
              namespace "%s";
              prefix amb;
              revision %s;
              rpc test-rpc;
              notification test-notification;
            }
            """.formatted(namespace, revision);
    }
}
