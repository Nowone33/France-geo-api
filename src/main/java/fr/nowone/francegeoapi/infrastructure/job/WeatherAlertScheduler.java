package fr.nowone.francegeoapi.infrastructure.job;

import fr.nowone.francegeoapi.infrastructure.database.sql.entity.WeatherAlertEntity;
import fr.nowone.francegeoapi.infrastructure.database.sql.repository.WeatherAlertRepository;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@EnableScheduling
public class WeatherAlertScheduler {

    private final WeatherAlertRepository weatherAlertRepository;

    public WeatherAlertScheduler(WeatherAlertRepository weatherAlertRepository) {
        this.weatherAlertRepository = weatherAlertRepository;
    }

    @Scheduled(cron = "0 0 * * * *")
    public void checkActiveAlerts() {
        List<WeatherAlertEntity> activeAlerts = weatherAlertRepository.findByIsActiveTrue();
        for (WeatherAlertEntity alert : activeAlerts){
            // Logique de vérification de la météo et envoi de notification/message RabbitMQ
        }

    }
}
