LocalTime stops at 23:59:59, so use java.time.Duration. Store it in the database as total seconds, and show it as HH:mm:ss in the API.

1. Converter (Duration ↔ seconds)
   java
   @Converter
   public class DurationSecondsConverter implements AttributeConverter<Duration, Long> {

   @Override
   public Long convertToDatabaseColumn(Duration duration) {
   return duration == null ? null : duration.getSeconds();
   }

   @Override
   public Duration convertToEntityAttribute(Long seconds) {
   return seconds == null ? null : Duration.ofSeconds(seconds);
   }
   }
2. Field in AewEntity
   java
   @Convert(converter = DurationSecondsConverter.class)
   @Column(name = "duration_seconds")
   private Duration duration;
   sql
   ALTER TABLE aew ADD COLUMN duration_seconds BIGINT;
3. Parse and format
   java
   public final class DurationUtils {

   private DurationUtils() {}

   public static Duration parse(String value) {
   String[] parts = value.split(":");
   return Duration.ofHours(Long.parseLong(parts[0]))
   .plusMinutes(Long.parseLong(parts[1]))
   .plusSeconds(Long.parseLong(parts[2]));
   }

   public static String format(Duration d) {
   if (d == null) return null;
   return String.format("%02d:%02d:%02d",
   d.toHours(), d.toMinutesPart(), d.toSecondsPart());
   }
   }
4. DTOs
   java
   public record AewRequest(
   @NotBlank String glidePathName,
   @NotNull
   @Pattern(regexp = "\\d{1,6}:[0-5]\\d:[0-5]\\d", message = "must be in HH:mm:ss format")
   String duration
   ) {}

public record AewResponse(Long id, String glidePathName, String duration) {}
5. Changes in the service
   java
   aew.setDuration(DurationUtils.parse(request.duration()));
   AewEntity saved = aewRepository.save(aew);

return new AewResponse(
saved.getId(),
glidePath.getGlidePathName(),
DurationUtils.format(saved.getDuration()));

For example, "125:30:45" is stored as 451845 and returned as "125:30:45".

Storing a number lets you sort, compare and sum the values correctly. A VARCHAR wouldn't, because as text "100:00:00" sorts before "25:00:00".