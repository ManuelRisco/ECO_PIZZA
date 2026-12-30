package com.ecopizza.shared.domain.port.out;

public interface DomainEventPublisherPort {

    void publish(Object event);
}
