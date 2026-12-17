package com.retailflow;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class MockitoConfigurationTest {

    @Mock
    private List<String> values;

    @Test
    void shouldStubAndVerifyMockedDependency() {
        when(values.get(0)).thenReturn("RetailFlow");

        String result = values.get(0);

        assertEquals("RetailFlow", result);
        verify(values).get(0);
    }
}
