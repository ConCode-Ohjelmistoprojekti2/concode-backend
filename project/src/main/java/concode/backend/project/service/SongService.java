package concode.backend.project.service;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.HashSet;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import concode.backend.project.dto.ChallengeResponse;
import concode.backend.project.dto.GuessRequest;
import concode.backend.project.dto.GuessResponse;
import concode.backend.project.dto.GuessResponse.AnswerResponse;
import concode.backend.project.dto.SurvivalRequest;
import concode.backend.project.dto.SurvivalSongGroup;
import concode.backend.project.model.Song;
import concode.backend.project.repository.SongRepository;

@Service
public class SongService {
    private record SurvivalCategory(Integer decade, String genre) {}

    private static final ZoneId DAILY_CHALLENGE_ZONE = ZoneId.of("Europe/Helsinki");

    private final SongRepository songRepository;
    private final Random random = new Random();

    public SongService(SongRepository songRepository) {
        this.songRepository = songRepository;

    }

    public ChallengeResponse getRandomChallenge() {
        Song song = getRandomSong();
        return toChallengeResponse("random", null, song);
    }

    public Optional<ChallengeResponse> getNextSurvivalChallenge(SurvivalRequest request) {
        Set<String> played = request.playedVideoIds() == null ? Set.of() : request.playedVideoIds();
        List<Song> candidates = survivalCatalog().stream()
                .filter(song -> request.decade() == null || request.decade().equals(survivalDecade(song)))
                .filter(song -> request.genre() == null || request.genre().equals(survivalGenre(song)))
                .filter(song -> !played.contains(song.getYoutubeVideoId()))
                .toList();
        return candidates.isEmpty() ? Optional.empty()
                : Optional.of(toChallengeResponse("random", null, candidates.get(random.nextInt(candidates.size()))));
    }

    public List<SurvivalSongGroup> getSurvivalOptions() {
        return survivalCatalog().stream()
                .collect(Collectors.groupingBy(song -> new SurvivalCategory(survivalDecade(song), survivalGenre(song)),
                        Collectors.counting()))
                .entrySet().stream()
                .map(entry -> new SurvivalSongGroup(entry.getKey().decade(), entry.getKey().genre(), entry.getValue()))
                .toList();
    }

    private List<Song> survivalCatalog() {
        Set<String> videoIds = new HashSet<>();
        return songRepository.findAll(Sort.by("id")).stream()
                .filter(song -> song.getYoutubeVideoId() != null && !song.getYoutubeVideoId().isBlank())
                .filter(song -> videoIds.add(song.getYoutubeVideoId()))
                .toList();
    }

    private Integer survivalDecade(Song song) {
        return song.getYear() == null ? null : Math.floorDiv(song.getYear(), 10) * 10;
    }

    private String survivalGenre(Song song) {
        return switch (normalize(song.getGenre()).replace(" ", "")) {
            case "pop", "kpop", "latinpop", "electropop", "synthpop", "britpop" -> "Pop";
            case "rock", "poprock", "alternativerock", "hardrock", "countryrock", "grunge",
                    "metal", "numetal", "symphonicmetal" -> "Rock & Metal";
            case "electronic", "edm", "dance", "eurodance", "disco", "reggaeton" -> "Dance & Electronic";
            case "hiphop", "rap", "rb", "soul", "funk" -> "Hip-Hop & R&B";
            default -> "Other";
        };
    }

    public ChallengeResponse getDailyChallenge() {
        LocalDate today = LocalDate.now(DAILY_CHALLENGE_ZONE);
        Song song = getDailySong(today);

        return toChallengeResponse("daily", today.toString(), song);
    }

    public GuessResponse checkGuess(GuessRequest guessRequest) {
        return checkGuess(guessRequest, false);
    }

    public GuessResponse checkSurvivalGuess(GuessRequest guessRequest) {
        return checkGuess(guessRequest, true);
    }

    private GuessResponse checkGuess(GuessRequest guessRequest, boolean acceptAliases) {
        Song song = findByYoutubeVideoId(guessRequest.getYoutubeVideoId());

        boolean correctTitle = matchesWithAllowedTypos(song.getTitle(), guessRequest.getTitleGuess());
        boolean correctArtist = matchesWithAllowedTypos(song.getArtist(), guessRequest.getArtistGuess());
        if (acceptAliases) {
            correctTitle = correctTitle || matchesAlias(song.getTitleAliases(), guessRequest.getTitleGuess());
            correctArtist = correctArtist || matchesAlias(song.getArtistAliases(), guessRequest.getArtistGuess());
        }
        boolean correctGenre = normalize(song.getGenre()).equals(normalize(guessRequest.getGenreGuess()));
        boolean correctYear = song.getYear() != null
                && song.getYear().equals(guessRequest.getYearGuess());

        AnswerResponse answer = new AnswerResponse(song.getTitle(), song.getArtist(), song.getYear(), song.getGenre());

        GuessResponse response = new GuessResponse(correctTitle, correctArtist, correctGenre, correctYear, answer);
        boolean genreOk = guessRequest.getGenreGuess() == null || correctGenre;
        boolean yearOk = guessRequest.getYearGuess() == null || correctYear;
        response.setComplete(correctTitle && correctArtist && genreOk && yearOk);
        return response;
    }

    public List<String> getAllGenres() {
        return songRepository.findAllDistinctGenres();
    }

    private ChallengeResponse toChallengeResponse(String type, String date, Song song) {
        return new ChallengeResponse(type, date, song.getYoutubeVideoId(),
                song.getGenre(),
                song.getYear());
    }

    private Song getRandomSong() {
        int songIndex = random.nextInt(getSongCount());
        return getSongAt(songIndex);
    }

    private Song getDailySong(LocalDate date) {
        int songIndex = (int) Math.floorMod(date.toEpochDay(), (long) getSongCount());
        return getSongAt(songIndex);
    }

    private int getSongCount() {
        long count = songRepository.count();

        if (count == 0) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No songs in database");
        }

        return (int) count;
    }

    private Song getSongAt(int index) {
        return songRepository.findAll(PageRequest.of(index, 1, Sort.by("id")))
                .getContent()
                .get(0);
    }

    private Song findByYoutubeVideoId(String youtubeVideoId) {
        return songRepository.findByYoutubeVideoId(youtubeVideoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown YouTube video id"));
    }

    private String normalize(String value) {
        if (value == null) {
            return "";
        }

        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{Alnum}\\s]", "")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private boolean matchesWithAllowedTypos(String expected, String guess) {
        String normalizedExpected = normalize(expected);
        String normalizedGuess = normalize(guess);

        if (normalizedExpected.equals(normalizedGuess)) {
            return true;
        }

        return levenshteinDistance(normalizedExpected,
                normalizedGuess) <= allowedTypoCount(normalizedExpected.length());
    }

    private boolean matchesAlias(String aliases, String guess) {
        String normalizedGuess = normalize(guess);
        return aliases != null && !normalizedGuess.isEmpty()
                && aliases.lines().map(this::normalize).anyMatch(normalizedGuess::equals);
    }

    private int allowedTypoCount(int answerLength) {
        if (answerLength <= 4) {
            return 0;
        }
        if (answerLength <= 8) {
            return 1;
        }
        return 2;
    }

    private int levenshteinDistance(String first, String second) {
        int[] previousRow = new int[second.length() + 1];
        int[] currentRow = new int[second.length() + 1];

        for (int column = 0; column <= second.length(); column++) {
            previousRow[column] = column;
        }

        for (int row = 1; row <= first.length(); row++) {
            currentRow[0] = row;
            for (int column = 1; column <= second.length(); column++) {
                int substitutionCost = first.charAt(row - 1) == second.charAt(column - 1) ? 0 : 1;
                currentRow[column] = Math.min(
                        Math.min(currentRow[column - 1] + 1, previousRow[column] + 1),
                        previousRow[column - 1] + substitutionCost);
            }

            int[] completedRow = previousRow;
            previousRow = currentRow;
            currentRow = completedRow;
        }

        return previousRow[second.length()];
    }
}
