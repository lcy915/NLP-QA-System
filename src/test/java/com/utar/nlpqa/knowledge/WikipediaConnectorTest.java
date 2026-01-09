package com.utar.nlpqa.knowledge;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for WikipediaConnector without real HTTP calls.
 */
class WikipediaConnectorTest {

    private WikipediaConnector connectorSpy;

    @BeforeEach
    void setup() {
        // Spy a real instance so we can override private methods
        connectorSpy = spy(new WikipediaConnector());
    }

    @Test
    void testSearchReturnsCachedSummary() {
        // Simulate resolveWikipediaTitle -> "Software_engineering"
        doReturn("Software_engineering").when(connectorSpy)
                .resolveWikipediaTitle("Software engineering");

        // Simulate fetchSummary -> "Software engineering is ..."
        try {
            doReturn("Software engineering is ...")
                    .when(connectorSpy)
                    .fetchSummary("Software_engineering");
        } catch (InterruptedException e) {
            fail(e);
        }

        String summary1 = connectorSpy.search("Software engineering");
        assertNotNull(summary1);
        assertTrue(summary1.contains("Software engineering"));

        // Call again to ensure cache is used (fetchSummary not called twice)
        String summary2 = connectorSpy.search("Software engineering");
        assertEquals(summary1, summary2);
        // verify fetchSummary called only once
        try {
            verify(connectorSpy, times(1)).fetchSummary("Software_engineering");
        } catch (InterruptedException e) {
            fail(e);
        }
    }

    @Test
    void testSearchReturnsNullIfNoTitle() {
        // Simulate resolveWikipediaTitle returning null
        doReturn(null).when(connectorSpy)
                .resolveWikipediaTitle("NonsenseTermXYZ");

        String summary = connectorSpy.search("NonsenseTermXYZ");
        assertNull(summary, "Should return null when no title resolved");
    }

    @Test
    void testSearchHandlesEmptyQuery() {
        assertNull(connectorSpy.search(""), "Empty query should return null");
        assertNull(connectorSpy.search(null), "Null query should return null");
    }
}
