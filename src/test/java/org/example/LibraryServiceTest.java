package org.example;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class) //tells JUnit to activate Mockito before running each test.
class LibraryServiceTest {
    @Mock //tells Mockito, generate fake objects for every marked field
    private EmailProvider emailProvider;
    @Mock
    private ResourceRepository resourceRepository;
    private LibraryService libraryService; //this is the real class in which we test its actual logic

    @BeforeEach
    void setUp() {
        libraryService = new LibraryService(emailProvider, resourceRepository);
    }

    @Test
    void checkoutResource_idNull_returnsFalse() throws Exception{
        //Rule 1
        boolean result = libraryService.checkoutResource(null, UUID.randomUUID().toString());
        assertFalse(result); //method is supposed to throw false
    }

    @Test
    void checkoutResource_isResourceAvailable_returnsFalse_noUpdate_noEmail() throws Exception{
        //Rule 2
        //Test for if the resource exists but it is not available
        //  -return false
        //  -do not update
        //  -do not send email

        UUID resourceId = UUID.randomUUID();

        when(resourceRepository.isResourceAvailable(any())).thenReturn(false);
        boolean result = libraryService.checkoutResource(resourceId, "email"); //assign id and email
        assertFalse(result); //method should immediately return false

        verify(resourceRepository).isResourceAvailable(resourceId); //verify that the availability check was performed
        verify(resourceRepository, never()).updateStatus(any(UUID.class),anyBoolean()); //verify updateStatus was NEVER called
        verifyNoInteractions(emailProvider); //verify that the email was never sent
    }

    @Test
    void checkoutResource_returnsTrue_updatesStatus_sendsEmail() throws Exception{
        //Rule 5
        UUID resourceId = UUID.randomUUID();
        String email = "email@email.com";

        //define that resource is available
        when(resourceRepository.isResourceAvailable(any())).thenReturn(true);

        //update succeeds
        when(resourceRepository.updateStatus(resourceId,false)).thenReturn(true);

        //email succeeds
        when(emailProvider.sendEmail(eq(email), contains(resourceId.toString()))).thenReturn(true);

        boolean result = libraryService.checkoutResource(resourceId, email);
        assertTrue(result);

        //must also verify the order of execution since it determines the outcome
        //isResourceAvailable -> updateStatus -> sendEmail

        InOrder inOrder = inOrder(emailProvider, resourceRepository);
        inOrder.verify(resourceRepository).isResourceAvailable(resourceId);
        inOrder.verify(resourceRepository).updateStatus(resourceId,false);
        inOrder.verify(emailProvider).sendEmail(eq(email), contains(resourceId.toString()));
        verifyNoMoreInteractions(resourceRepository,emailProvider);



    }
    @Test
    void checkoutResource_updateReturnsFalse_databaseFailureException_noEmail() throws Exception{
        //Rule 3
        //updateStatus returns false, throw DatabaseFailureException, do NOT send email

        UUID resourceId = UUID.randomUUID();

        when(resourceRepository.isResourceAvailable(resourceId)).thenReturn(true);
        when(resourceRepository.updateStatus(resourceId,false)).thenReturn(false);

        assertThrows(DatabaseFailureException.class, () -> libraryService.checkoutResource(resourceId, "email"));

        verify(resourceRepository).isResourceAvailable(resourceId);
        verify(resourceRepository).updateStatus(resourceId,false);

        //email must not send if DB update fails
        verifyNoInteractions(emailProvider);
    }

    @Test
    void checkoutResource_updateStatusDBException_noEmail() throws Exception{
        //rule 4 - available, updateStatus with DB exception, no email
        UUID resourceId = UUID.randomUUID();
        String email = "email@email.com";

        when(resourceRepository.isResourceAvailable(resourceId)).thenReturn(true);
        when(resourceRepository.updateStatus(resourceId,false)).thenThrow(new DatabaseFailureException("Database Failure Exception"));
        assertThrows(DatabaseFailureException.class, () -> libraryService.checkoutResource(resourceId, email));

        verify(resourceRepository).isResourceAvailable(resourceId);
        verify(resourceRepository).updateStatus(resourceId,false);
        verifyNoInteractions(emailProvider);
    }

    @Test
    void checkoutResource_emailReturnsFalse_ThrowsEmailFailureException() throws Exception{
        //rule 6
        UUID resourceId = UUID.randomUUID();
        String email = "email@email.com";
        when(resourceRepository.isResourceAvailable(resourceId)).thenReturn(true);
        when(resourceRepository.updateStatus(resourceId,false)).thenReturn(true);
        when(emailProvider.sendEmail(eq(email), contains(resourceId.toString()))).thenReturn(false);
        assertThrows(EmailFailureException.class, () -> libraryService.checkoutResource(resourceId, email));
        verify(resourceRepository).isResourceAvailable(resourceId);
        verify(resourceRepository).updateStatus(resourceId,false);
        verify(emailProvider).sendEmail(eq(email), contains(resourceId.toString()));
    }

    @Test
    void checkoutResource_emailThrowsEmailFailureException() throws Exception{
        UUID resourceId = UUID.randomUUID();
        String email = "email@email.com";
        when(resourceRepository.isResourceAvailable(resourceId)).thenReturn(true);
        when(resourceRepository.updateStatus(resourceId,false)).thenReturn(true);
        when(emailProvider.sendEmail(eq(email), anyString())).thenThrow(new EmailFailureException("Email Failure Exception"));
        assertThrows(EmailFailureException.class, () -> libraryService.checkoutResource(resourceId, email));

        verify(resourceRepository).isResourceAvailable(resourceId);
        verify(resourceRepository).updateStatus(resourceId,false);
        verify(emailProvider).sendEmail(eq(email), contains(resourceId.toString()));
    }


}
