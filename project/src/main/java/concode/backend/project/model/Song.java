package concode.backend.project.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Song {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;
    private String artist;
    private String youtubeVideoId;
    @Column(name = "release_year")
    private Integer year;
    private String genre;
    @Column(columnDefinition = "text")
    private String titleAliases;
    @Column(columnDefinition = "text")
    private String artistAliases;

    public Song() {
    }

    public Song(String title, String artist, String youtubeVideoId, String genre, Integer year) {
        this.title = title;
        this.artist = artist;
        this.youtubeVideoId = youtubeVideoId;
        this.genre = genre;
        this.year = year;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getArtist() {
        return artist;
    }

    public void setArtist(String artist) {
        this.artist = artist;
    }

    public String getYoutubeVideoId() {
        return youtubeVideoId;
    }

    public void setYoutubeVideoId(String youtubeVideoId) {
        this.youtubeVideoId = youtubeVideoId;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getYear() {
        return year;
    }

    public void setYear(Integer year) {
        this.year = year;
    }

    public String getGenre() {
        return genre;
    }

    public void setGenre(String genre) {
        this.genre = genre;
    }

    public String getTitleAliases() {
        return titleAliases;
    }

    public void setTitleAliases(String titleAliases) {
        this.titleAliases = titleAliases;
    }

    public String getArtistAliases() {
        return artistAliases;
    }

    public void setArtistAliases(String artistAliases) {
        this.artistAliases = artistAliases;
    }
}
