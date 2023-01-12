package de.vdw.it.hamqtt.utils;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.javalite.common.Util;
import lombok.experimental.UtilityClass;

@UtilityClass
public class TopicUtils {
  private static final String RELATIVE_TOPIC = "~";

  public static final String COMMAND_TOPIC = "set";

  public static final String DEVICE_TRIGGER_ROOT_TOPIC = "ha2mqtt";

  public static final String DELIMITER = "/";

  public static String buildTopic(List<Object> topics) {
    List<Object> filteredList =
        topics.stream().filter(ObjectUtils::anyNotNull).collect(Collectors.toList());
    return Util.join(filteredList, DELIMITER);
  }

  public static String buildTopic(String... topics) {
    return buildTopic(Arrays.asList(topics).stream().filter(Objects::nonNull).map(s -> (Object) s)
        .collect(Collectors.toList()));
  }

  public static String getRelativeTopic(String topic) {
    return buildTopic(RELATIVE_TOPIC, topic);
  }

  public static String removeRelativeTopic(String topic) {
    return StringUtils.remove(topic, RELATIVE_TOPIC + DELIMITER);
  }

  public boolean isRelativeTopic(String topic) {
    return topic.startsWith(RELATIVE_TOPIC + DELIMITER);
  }
}
