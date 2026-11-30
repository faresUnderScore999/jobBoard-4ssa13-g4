package com.example.cours_service.service;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

@Service
public class IdGenerator {

    private final MongoTemplate mongoTemplate;

    public IdGenerator(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    /**
     * Atomically generates the next sequential Long id for the given collection,
     * using a MongoDB counters collection.
     *
     * @param collection the logical collection name
     * @return the next generated id (starting at 1)
     */
    public Long nextId(String collection) {
        Query query = new Query(Criteria.where("_id").is(collection));
        Update update = new Update().inc("seq", 1);
        Counter counter = mongoTemplate.findAndModify(
                query, update,
                FindAndModifyOptions.options().upsert(true).returnNew(true),
                Counter.class, "counters"
        );
        if (counter == null || counter.getSeq() == null) {
            // Fallback: initialize the counter at 1.
            Counter c = new Counter();
            c.setId(collection);
            c.setSeq(1L);
            mongoTemplate.save(c, "counters");
            return 1L;
        }
        return counter.getSeq();
    }

    public static class Counter {
        @Id private String id;
        private Long seq;

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public Long getSeq() {
            return seq;
        }

        public void setSeq(Long seq) {
            this.seq = seq;
        }
    }
}
