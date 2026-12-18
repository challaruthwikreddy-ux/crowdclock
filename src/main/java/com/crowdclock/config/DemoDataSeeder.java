package com.crowdclock.config;

import com.crowdclock.domain.CrowdSnapshot;
import com.crowdclock.domain.CrowdZone;
import com.crowdclock.domain.Event;
import com.crowdclock.repository.EventRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DemoDataSeeder {
    @Bean
    CommandLineRunner seedCrowdClock(EventRepository eventRepository) {
        return args -> {
            if (eventRepository.existsByName("SRU Innovation & Research Expo")) return;

            Event expo = new Event("SRU Innovation & Research Expo", "SRiX Auditorium, SR University",
                    LocalDate.now(), "Academic & innovation", "School of Computer Science & Artificial Intelligence",
                    LocalTime.of(9, 0), LocalTime.of(18, 0), 4800);
            expo.addZone(new CrowdZone("Main Entrance", 1400, 840, 52, 8));
            expo.addZone(new CrowdZone("SRiX Auditorium", 900, 744, 92, 17));
            expo.addZone(new CrowdZone("Exhibition Commons", 1800, 1300, 245, 21));
            expo.addZone(new CrowdZone("Food Court", 900, 610, 178, 18));
            expo.addZone(new CrowdZone("South Parking", 1800, 640, 30, 7));

            int[] crowd = { 2560, 2710, 2900, 3050, 3260, 3420, 3580, 3710, 3820, 3940, 4010, 4134 };
            int[] queue = { 190, 225, 246, 270, 302, 341, 375, 419, 452, 498, 530, 597 };
            int[] wait = { 8, 8, 9, 10, 10, 11, 12, 13, 14, 15, 16, 17 };
            LocalDateTime now = LocalDateTime.now();
            for (int i = 0; i < crowd.length; i++) {
                expo.addSnapshot(new CrowdSnapshot(crowd[i], queue[i], wait[i], now.minusMinutes((crowd.length - i - 1) * 5L)));
            }

            Event cultural = new Event("SRU Campus Cultural Evening", "SR University Campus Grounds",
                    LocalDate.now().plusDays(1), "Cultural", "University-wide",
                    LocalTime.of(17, 0), LocalTime.of(21, 30), 5200);
            cultural.addZone(new CrowdZone("Main Entrance", 1800, 0, 0, 0));
            cultural.addZone(new CrowdZone("Central Courtyard", 3000, 0, 0, 0));
            cultural.addZone(new CrowdZone("Food Court", 1100, 0, 0, 0));

            eventRepository.save(expo);
            eventRepository.save(cultural);
        };
    }
}
