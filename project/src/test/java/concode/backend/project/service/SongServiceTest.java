package concode.backend.project.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import concode.backend.project.dto.ChallengeResponse;
import concode.backend.project.dto.GuessRequest;
import concode.backend.project.dto.GuessResponse;
import concode.backend.project.dto.SurvivalRequest;
import concode.backend.project.dto.SurvivalSongGroup;
import concode.backend.project.model.Song;
import concode.backend.project.repository.SongRepository;

class SongServiceTest {

    private SongService songService;

    @BeforeEach
    void setUp() {
        SongRepository songRepository = mock(SongRepository.class);
        Song song = new Song("Never Gonna Give You Up", "Rick Astley", "dQw4w9WgXcQ", "Pop", 1987);

        when(songRepository.count()).thenReturn(1L);
        when(songRepository.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(song)));
        when(songRepository.findByYoutubeVideoId("dQw4w9WgXcQ")).thenReturn(Optional.of(song));

        songService = new SongService(songRepository);
    }

    @Test
    void dailyChallengeContainsExpectedData() {
        ChallengeResponse response = songService.getDailyChallenge();

        assertEquals("daily", response.getType());
        assertNotNull(response.getDate());
        assertNotNull(response.getYoutubeVideoId());
    }

    @Test
    void randomChallengeContainsExpectedData() {
        ChallengeResponse response = songService.getRandomChallenge();

        assertEquals("random", response.getType());
        assertNull(response.getDate());
        assertNotNull(response.getYoutubeVideoId());
    }

    @Test
    void filtersSurvivalPoolAndExcludesPlayedVideos() {
        SongRepository repository = mock(SongRepository.class);
        when(repository.findAll(any(Sort.class))).thenReturn(List.of(
                new Song("One", "Artist", "first", "Pop", 2000),
                new Song("Two", "Artist", "second", "K-Pop", 2009),
                new Song("Three", "Artist", "third", "Alternative Rock", 2005),
                new Song("Four", "Artist", "fourth", "Pop", 2010)));
        SongService service = new SongService(repository);

        assertTrue(service.getSurvivalOptions().contains(new SurvivalSongGroup(2000, "Pop", 2)));
        assertTrue(service.getSurvivalOptions().contains(new SurvivalSongGroup(2000, "Rock & Metal", 1)));
        ChallengeResponse remaining = service.getNextSurvivalChallenge(new SurvivalRequest(2000, "Pop", Set.of("first")))
                .orElseThrow();
        assertEquals("second", remaining.getYoutubeVideoId());
        assertEquals("K-Pop", remaining.getGenre());
        assertTrue(service.getNextSurvivalChallenge(new SurvivalRequest(2000, "Pop", Set.of("first", "second"))).isEmpty());
    }

    @Test
    void acceptsNormalizedSurvivalAliasesWithoutChangingDailyMatching() {
        SongRepository repository = mock(SongRepository.class);
        Song song = new Song("Single Ladies", "Beyoncé", "video", "Pop", 2008);
        song.setTitleAliases("Single Ladies (Put a Ring on It)\nOther Title");
        song.setArtistAliases("Queen Bey");
        when(repository.findByYoutubeVideoId("video")).thenReturn(Optional.of(song));
        SongService service = new SongService(repository);
        GuessRequest request = new GuessRequest("video", "SINGLE LADIES (PUT A RING ON IT)", "Queen Bey!", (String) null, null);

        assertTrue(service.checkSurvivalGuess(request).isComplete());
        assertEquals("Single Ladies", service.checkSurvivalGuess(request).getAnswer().getTitle());
        assertFalse(service.checkGuess(request).isComplete());
        assertFalse(service.checkSurvivalGuess(new GuessRequest("video", "Other Titlx", "Queen Bey", (String) null, null)).isCorrectTitle());
    }

    @Test
    void correctGuessMarksTitleAndArtistAsCorrect() {
        GuessRequest request = new GuessRequest(
                "dQw4w9WgXcQ",
                "Never Gonna Give You Up",
                "Rick Astley",
                "pop",
                1987);

        GuessResponse response = songService.checkGuess(request);

        assertTrue(response.isCorrectTitle());
        assertTrue(response.isCorrectArtist());
        assertTrue(response.isCorrectYear());
        assertTrue(response.isCorrectGenre());
        assertTrue(response.isComplete());
        assertEquals(1987, response.getAnswer().getYear());
        assertEquals("Pop", response.getAnswer().getGenre());
    }

    @Test
    void acceptsSmallTyposInLongTitleAndArtist() {
        GuessRequest request = new GuessRequest(
                "dQw4w9WgXcQ",
                "Never Gonna Gave You Uq",
                "Rick Astely",
                "Pop",
                1987);

        GuessResponse response = songService.checkGuess(request);

        assertTrue(response.isCorrectTitle());
        assertTrue(response.isCorrectArtist());
        assertTrue(response.isComplete());
    }

    @Test
    void acceptsFormattingDifferencesBeforeCheckingTypos() {
        GuessRequest request = new GuessRequest(
                "dQw4w9WgXcQ",
                "  NEVER, GONNA   GIVE YOU UP!  ",
                "RICK ASTLEY",
                "Pop",
                1987);

        GuessResponse response = songService.checkGuess(request);

        assertTrue(response.isCorrectTitle());
        assertTrue(response.isCorrectArtist());
    }

    @Test
    void rejectsMoreTyposThanTheLimit() {
        GuessRequest request = new GuessRequest(
                "dQw4w9WgXcQ",
                "Never Gonxa Gave You Uq",
                "Rick Astley",
                "Pop",
                1987);

        GuessResponse response = songService.checkGuess(request);

        assertFalse(response.isCorrectTitle());
        assertTrue(response.isCorrectArtist());
        assertFalse(response.isComplete());
    }
}
