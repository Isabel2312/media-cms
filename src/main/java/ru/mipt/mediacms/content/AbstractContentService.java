package ru.mipt.mediacms.content;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;
import ru.mipt.mediacms.common.NotFoundException;
import ru.mipt.mediacms.security.CurrentUser;

public abstract class AbstractContentService<E extends BaseContent, Q, R> {

    private final JpaRepository<E, Long> repository;
    private final ApplicationEventPublisher eventPublisher;

    protected AbstractContentService(JpaRepository<E, Long> repository, ApplicationEventPublisher eventPublisher) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
    }

    public abstract ContentType type();

    protected abstract E newEntity();

    protected abstract void apply(Q request, E entity);

    protected abstract R toResponse(E entity);

    @Transactional(readOnly = true)
    public Page<R> findAll(Pageable pageable) {
        return repository.findAll(pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public R findById(Long id) {
        return toResponse(getOrThrow(id));
    }

    @Transactional(readOnly = true)
    public boolean exists(Long id) {
        return repository.existsById(id);
    }

    @Transactional
    public R create(Q request, CurrentUser user) {
        E entity = newEntity();
        apply(request, entity);
        entity.setCreatedBy(user.username());
        return toResponse(repository.save(entity));
    }

    @Transactional
    public R update(Long id, Q request, CurrentUser user) {
        E entity = getOrThrow(id);
        checkCanModify(entity, user);
        apply(request, entity);
        return toResponse(repository.saveAndFlush(entity));
    }

    @Transactional
    public void delete(Long id, CurrentUser user) {
        E entity = getOrThrow(id);
        checkCanModify(entity, user);
        repository.delete(entity);
        eventPublisher.publishEvent(new ContentDeletedEvent(type(), id));
    }

    private E getOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Контент " + type() + " с id=" + id + " не найден"));
    }

    private void checkCanModify(E entity, CurrentUser user) {
        if (!user.canModify(entity.getCreatedBy())) {
            throw new AccessDeniedException("Изменять контент может только его создатель или администратор");
        }
    }
}
