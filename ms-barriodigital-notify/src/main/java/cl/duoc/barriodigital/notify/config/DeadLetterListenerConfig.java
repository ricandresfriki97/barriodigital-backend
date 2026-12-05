package cl.duoc.barriodigital.notify.config;

import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.support.converter.SimpleMessageConverter;
import org.springframework.boot.autoconfigure.amqp.SimpleRabbitListenerContainerFactoryConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Fábrica de listeners solo para las DLQ: lee el mensaje "tal cual" (texto), sin convertir el JSON a una clase.
 * Así un mensaje que falló por cualquier motivo igual se puede registrar en el log.
 */
@Configuration
public class DeadLetterListenerConfig {

    @Bean
    public SimpleRabbitListenerContainerFactory dlqListenerFactory(
            SimpleRabbitListenerContainerFactoryConfigurer configurer, ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        configurer.configure(factory, connectionFactory);   // mismas reglas: ACK manual, prefetch 1
        factory.setMessageConverter(new SimpleMessageConverter());
        return factory;
    }
}
