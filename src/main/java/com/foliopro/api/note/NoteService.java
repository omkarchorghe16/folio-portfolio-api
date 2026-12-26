package com.foliopro.api.note;

import com.foliopro.api.auth.CurrentUser;
import com.foliopro.api.note.NoteDtos.NoteRequest;
import com.foliopro.api.note.NoteDtos.NoteResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

/**
 * The caller's own notes. The owner is always the signed-in person, never a value from the request, so nobody (the admin
 * included) reaches the notes of another account. A call without a token (local runs) is the admin, account 1.
 */
@Service
public class NoteService {
    private static final long ADMIN_ACCOUNT_ID = 1L;

    private final NoteRepository noteRepository;
    private final CurrentUser currentUser;

    public NoteService(NoteRepository noteRepository, CurrentUser currentUser) {
        this.noteRepository = noteRepository;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> listNotes() {
        return noteRepository.findByUserIdOrderByCreatedAtDescIdDesc(ownerId()).stream()
                .map(NoteService::toResponse)
                .toList();
    }

    @Transactional
    public NoteResponse createNote(NoteRequest request) {
        NoteEntity note = new NoteEntity(ownerId());
        apply(request, note);
        return toResponse(noteRepository.save(note));
    }

    @Transactional
    public NoteResponse updateNote(Long id, NoteRequest request) {
        NoteEntity note = findOwned(id);
        apply(request, note);
        return toResponse(note);
    }

    @Transactional
    public void deleteNote(Long id) {
        noteRepository.delete(findOwned(id));
    }

    private long ownerId() {
        return currentUser.resolveUserId(null, ADMIN_ACCOUNT_ID);
    }

    private NoteEntity findOwned(Long id) {
        return noteRepository.findByIdAndUserId(id, ownerId())
                .orElseThrow(() -> new NoSuchElementException("Note " + id + " not found"));
    }

    private static void apply(NoteRequest request, NoteEntity note) {
        note.change(request.title(), request.body(), request.done());
        if (request.kind() != null) {
            note.moveTo(request.kind());
        }
    }

    private static NoteResponse toResponse(NoteEntity note) {
        return new NoteResponse(note.getId(), note.getKind(), note.getTitle(), note.getBody(), note.isDone(),
                note.getCreatedAt(), note.getUpdatedAt());
    }
}
