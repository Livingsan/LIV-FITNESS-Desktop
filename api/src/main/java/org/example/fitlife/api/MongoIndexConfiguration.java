package org.example.fitlife.api;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

@Configuration
public class MongoIndexConfiguration {
    @Bean
    ApplicationRunner ensureIdentityIndexes(MongoTemplate mongo) {
        return arguments -> {
            mongo.indexOps("login").ensureIndex(
                    new Index().on("username", Sort.Direction.ASC).unique().named("uniq_login_username"));
            mongo.indexOps("members").ensureIndex(
                    new Index().on("email", Sort.Direction.ASC).unique().named("uniq_member_email"));
        };
    }
}
