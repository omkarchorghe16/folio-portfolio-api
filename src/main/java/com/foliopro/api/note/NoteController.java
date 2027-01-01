package com.foliopro.api.note;

import com.foliopro.api.note.NoteDtos.NoteRequest;
import com.foliopro.api.note.NoteDtos.NoteResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/notes")
@Tag(name = "My notes", description = "The signed-in person's own short notes (kind NOTE) and to-do lists (kind TODO)")
public class NoteController {
    private final NoteService noteService;

    public NoteController(NoteService noteService) {
        this.noteService = noteService;
    }

    @GetMapping
    @Operation(summary = "List my notes", description = "Newest first, notes and to-do lists together. Only the caller's own.")
    public List<NoteResponse> listNotes() {
        return noteService.listNotes();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a note",
            description = "Saves a note or a to-do of the signed-in person for the Notes page and returns it with "
                    + "its ID.")
    public NoteResponse createNote(@Valid @RequestBody NoteRequest request) {
        return noteService.createNote(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Change a note", description = "404 for a note that is not the caller's.")
    public NoteResponse updateNote(@PathVariable Long id, @Valid @RequestBody NoteRequest request) {
        return noteService.updateNote(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a note", description = "404 for a note that is not the caller's.")
    public void deleteNote(@PathVariable Long id) {
        noteService.deleteNote(id);
    }
}
