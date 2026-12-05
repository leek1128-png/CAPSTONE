package capstone.capstoneproject.config.databaseSource;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("h2")
public class H2DatabaseSource implements DatabaseSource {
    @Override
    public String profile() {
        return "h2";
    }
}
