Give code for both put and patch at service and repo layer
I'll show both implementations using Spring Boot + Spring Data JPA + Hibernate + Java 8.

The distinction in the implementation will be:

PUT: Replace the complete collection. Update existing records, insert new records, and delete records missing from the request.

PATCH: Apply partial changes. Update existing records and insert new records, without deleting records missing from the request.

I'll assume Item is a child entity belonging to a Parent.

1. DTO and entity
   ItemDTO.java

public class ItemDTO {
private Long id;
private String name;
private String status;

    // Getters and setters
}

Item.java

@Entity
@Table(name = "items")
public class Item {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long parentId;

    private String name;

    private String status;

    // Getters and setters
}

2. Repository layer
   You can use the same repository for both PUT and PATCH.

ItemRepository.java

@Repository
public interface ItemRepository extends JpaRepository<Item, Long> {

    List<Item> findByParentId(Long parentId);

    List<Item> findByParentIdAndIdIn(
            Long parentId,
            Collection<Long> ids
    );

    void deleteByParentIdAndIdNotIn(
            Long parentId,
            Collection<Long> ids
    );
}

For PUT, we need to identify records that are no longer present.

For PATCH, we only need to fetch the records being updated.

3. Service layer — PUT implementation
   ItemService.java

@Service
public class ItemService {

    private final ItemRepository itemRepository;

    public ItemService(ItemRepository itemRepository) {
        this.itemRepository = itemRepository;
    }

    @Transactional
    public void replaceItems(Long parentId, List<ItemDTO> dtos) {

        // Fetch all existing records for this parent
        List<Item> existingItems =
                itemRepository.findByParentId(parentId);

        Map<Long, Item> existingMap = existingItems.stream()
                .collect(Collectors.toMap(
                        Item::getId,
                        Function.identity()
                ));

        Set<Long> receivedIds = new HashSet<>();

        List<Item> itemsToSave = new ArrayList<>();

        for (ItemDTO dto : dtos) {

            Item item;

            if (dto.getId() != null) {

                // Prevent duplicate IDs in request
                if (!receivedIds.add(dto.getId())) {
                    throw new IllegalArgumentException(
                            "Duplicate item ID: " + dto.getId()
                    );
                }

                // ID must belong to this parent
                item = existingMap.get(dto.getId());

                if (item == null) {
                    throw new IllegalArgumentException(
                            "Invalid item ID: " + dto.getId()
                    );
                }

            } else {
                // New record
                item = new Item();
                item.setParentId(parentId);
            }

            // Apply DTO values
            item.setName(dto.getName());
            item.setStatus(dto.getStatus());

            itemsToSave.add(item);
        }

        // Identify records absent from the incoming collection
        List<Item> itemsToDelete = existingItems.stream()
                .filter(item -> !receivedIds.contains(item.getId()))
                .collect(Collectors.toList());

        // Delete removed records
        itemRepository.deleteAll(itemsToDelete);

        // Update existing + insert new records
        itemRepository.saveAll(itemsToSave);
    }
}

Important: An empty PUT list will delete all existing items belonging to that parent. That's consistent with full replacement semantics.

4. Service layer — PATCH implementation
   Here, we don't fetch the entire collection. We only fetch records whose IDs are present in the incoming DTOs.

@Transactional
public void updateItems(Long parentId, List<ItemDTO> dtos) {

    Set<Long> ids = dtos.stream()
            .map(ItemDTO::getId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());

    // Fetch only the requested existing records
    Map<Long, Item> existingMap = ids.isEmpty()
            ? Collections.emptyMap()
            : itemRepository.findByParentIdAndIdIn(parentId, ids)
                    .stream()
                    .collect(Collectors.toMap(
                            Item::getId,
                            Function.identity()
                    ));

    // Validate that all supplied IDs belong to this parent
    if (existingMap.size() != ids.size()) {
        throw new IllegalArgumentException(
                "One or more item IDs are invalid"
        );
    }

    List<Item> itemsToSave = new ArrayList<>();

    for (ItemDTO dto : dtos) {

        Item item;

        if (dto.getId() != null) {

            item = existingMap.get(dto.getId());

        } else {

            // Create new record
            item = new Item();
            item.setParentId(parentId);
        }

        item.setName(dto.getName());
        item.setStatus(dto.getStatus());

        itemsToSave.add(item);
    }

    // Update existing + insert new records
    itemRepository.saveAll(itemsToSave);
}

Notice the difference:

PATCH doesn't load unrelated records.

PATCH doesn't delete anything.

PATCH only touches the records included in the request.

New DTOs are inserted.

One caveat: this PATCH implementation assumes each supplied DTO contains the complete values for that record. If PATCH is supposed to support individual field changes, you'll need null-aware field merging instead of blindly setting every field.

5. Repository summary
   Your repository interface needs these methods:

public interface ItemRepository extends JpaRepository<Item, Long> {

    List<Item> findByParentId(Long parentId);

    List<Item> findByParentIdAndIdIn(
            Long parentId,
            Collection<Long> ids
    );
}

No separate repositories are needed for PUT and PATCH.

6. Comparison
   Operation

PUT

PATCH

Fetch records

All parent records

Only requested IDs

Existing ID

Update

Update

Null ID

Insert

Insert

Missing DB record

Delete

Retain

Empty request

Delete all

Do nothing

Transaction

Required

Required

7. A few production considerations
   Before deploying, consider these:

Concurrency: Two users updating the same collection simultaneously can overwrite each other's changes. Consider adding @Version for optimistic locking.

Validation: Validate duplicate IDs, parent ownership, mandatory fields and business constraints.

Batch performance: For large collections, configure Hibernate JDBC batching. saveAll() alone doesn't guarantee batching.

Database constraints: Use foreign keys and appropriate indexes on parent_id.

My final recommendation
I'd implement both endpoints only if the application genuinely needs both behaviors.

PUT for complete collection replacement.

PATCH for partial collection synchronization.

One important qualification: these examples assume Spring Data JPA. If you're implementing this in the same plain Java 8 project you previously described, the repository implementation and transaction management need to use JDBC instead; @Transactional won't work without a Spring-managed transaction.

im using spring boot 3.x java 23
Good. Then the previous implementation is compatible with your stack:

Spring Boot 3.x

Java 23

Spring Data JPA

Hibernate 6

jakarta.persistence (not javax.persistence)

You don't need a different implementation just because you're using Java 23.

A few adjustments I'd make
1. Entity imports

Use jakarta.persistence:

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

2. Add optimistic locking

If multiple users can update the same records, consider:

@Version
private Long version;

Hibernate will use this to detect conflicting updates rather than silently allowing one user's changes to overwrite another's.

3. Repository

Your repository remains the same:

public interface ItemRepository extends JpaRepository<Item, Long> {

    List<Item> findByParentId(Long parentId);

    List<Item> findByParentIdAndIdIn(
            Long parentId,
            Collection<Long> ids
    );
}

4. Transaction management

Spring Boot automatically configures transaction management when the relevant dependencies are present.

Use:

import org.springframework.transaction.annotation.Transactional;

Put @Transactional on the public service methods.

One thing I want to clarify before finalizing your implementation:
Are you using Spring Data JPA/Hibernate or JdbcTemplate?

Spring Boot 3.x doesn't automatically mean you're using JPA. The optimal bulk insert/update strategy depends on that choice.