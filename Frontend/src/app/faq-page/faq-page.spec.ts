import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';

import { FaqComponent } from './faq-page';
import { ApiService, FaqItem } from '../services/api';
import { AuthService } from '../services/auth';
import { AuthUser, UserRole } from '../services/auth.types';

describe('FaqComponent', () => {
  const faqs: FaqItem[] = [
    { id: 1, question: 'Question?', answer: 'A long answer.' }
  ];

  let fixture: ComponentFixture<FaqComponent>;
  let component: FaqComponent;
  let apiService: {
    getFaqs: ReturnType<typeof vi.fn>;
    createFaq: ReturnType<typeof vi.fn>;
    updateFaq: ReturnType<typeof vi.fn>;
    deleteFaq: ReturnType<typeof vi.fn>;
  };

  async function createComponent(role: UserRole) {
    apiService = {
      getFaqs: vi.fn(() => of(faqs)),
      createFaq: vi.fn(() => of({ id: 2, question: 'New question?', answer: 'A different long answer.' })),
      updateFaq: vi.fn(() => of({ id: 1, question: 'Updated question?', answer: 'An updated long answer.' })),
      deleteFaq: vi.fn(() => of({ message: 'FAQ deleted successfully.' }))
    };

    const user: AuthUser = {
      userId: 1,
      email: 'user@cs.hacettepe.edu.tr',
      firstName: 'Test',
      lastName: 'User',
      role,
      eligibleForInternship: role === 'STUDENT' ? true : null
    };

    const authService = {
      currentUser$: of(user),
      ensureAuthenticated: vi.fn(() => of(true))
    };

    await TestBed.configureTestingModule({
      imports: [FaqComponent],
      providers: [
        provideRouter([]),
        { provide: ApiService, useValue: apiService },
        { provide: AuthService, useValue: authService }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(FaqComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  }

  afterEach(() => {
    vi.restoreAllMocks();
    TestBed.resetTestingModule();
  });

  it('loads FAQs from ApiService', async () => {
    await createComponent('STUDENT');

    expect(apiService.getFaqs).toHaveBeenCalled();
    expect(component.faqs).toEqual(faqs);
  });

  it('shows CRUD controls for admins', async () => {
    await createComponent('ADMIN');

    const text = fixture.nativeElement.textContent;
    expect(text).toContain('Yeni Soru Ekle');
    expect(text).toContain('Duzenle');
    expect(text).toContain('Sil');
  });

  it('hides CRUD controls for non-admin users', async () => {
    await createComponent('STUDENT');

    const text = fixture.nativeElement.textContent;
    expect(text).not.toContain('Yeni Soru Ekle');
    expect(text).not.toContain('Duzenle');
    expect(text).not.toContain('Sil');
  });

  it('creates a FAQ and refreshes the list', async () => {
    vi.spyOn(window, 'alert').mockImplementation(() => {});
    await createComponent('ADMIN');

    component.addNewFaq();
    component.faqForm.setValue({
      question: 'New question?',
      answer: 'A different long answer.'
    });
    component.submitNewFaq();

    expect(apiService.createFaq).toHaveBeenCalledWith({
      question: 'New question?',
      answer: 'A different long answer.'
    });
    expect(apiService.getFaqs).toHaveBeenCalledTimes(2);
  });

  it('updates a FAQ and refreshes the list', async () => {
    vi.spyOn(window, 'alert').mockImplementation(() => {});
    await createComponent('ADMIN');

    component.startEdit(faqs[0]);
    component.editForm.setValue({
      question: 'Updated question?',
      answer: 'An updated long answer.'
    });
    component.submitEdit(1);

    expect(apiService.updateFaq).toHaveBeenCalledWith({
      question: 'Updated question?',
      answer: 'An updated long answer.'
    }, 1);
    expect(apiService.getFaqs).toHaveBeenCalledTimes(2);
  });

  it('deletes a FAQ and refreshes the list', async () => {
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    await createComponent('ADMIN');

    component.removeID(1);

    expect(apiService.deleteFaq).toHaveBeenCalledWith(1);
    expect(apiService.getFaqs).toHaveBeenCalledTimes(2);
  });
});
