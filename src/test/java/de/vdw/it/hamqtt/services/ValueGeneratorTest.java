package de.vdw.it.hamqtt.services;

import de.vdw.it.hamqtt.devices.Device;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

class ValueGeneratorTest {

  @Mock private TopicGenerator topicGenerator;
  @InjectMocks private ValueGenerator underTest;

  @Test
  void getValues() {}

  @Nested
  class WhenGettingValues {
    @Mock private Device device;

    @BeforeEach
    void setup() {}
  }
}
