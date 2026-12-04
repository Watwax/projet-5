import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { Subject, of, throwError } from 'rxjs';

import { PostService } from '../../../../core/services/post.service';
import { TopicService } from '../../../../core/services/topic.service';
import { PostCreateComponent } from './post-create.component';

describe('PostCreateComponent', () => {
  let fixture: ComponentFixture<PostCreateComponent>;
  let el: HTMLElement;
  let router: Router;
  const topicService = { getAll: jest.fn() };
  const postService = { create: jest.fn() };

  beforeEach(async () => {
    jest.clearAllMocks();
    topicService.getAll.mockReturnValue(
      of([
        { id: 1, name: 'Java', description: 'JVM', subscribed: false },
        { id: 2, name: 'Angular', description: 'Front', subscribed: true },
      ]),
    );
    await TestBed.configureTestingModule({
      imports: [PostCreateComponent],
      providers: [
        provideRouter([]),
        { provide: TopicService, useValue: topicService },
        { provide: PostService, useValue: postService },
      ],
    }).compileComponents();
    router = TestBed.inject(Router);
    jest.spyOn(router, 'navigate').mockResolvedValue(true);
    fixture = TestBed.createComponent(PostCreateComponent);
    el = fixture.nativeElement;
    fixture.detectChanges();
  });

  const submitButton = () => el.querySelector<HTMLButtonElement>('button[type="submit"]')!;

  function type(selector: string, value: string): void {
    const field = el.querySelector<HTMLInputElement | HTMLTextAreaElement>(selector)!;
    field.value = value;
    field.dispatchEvent(new Event('input'));
    field.dispatchEvent(new Event('blur'));
  }

  function fill(topicIndex = 2, title = 'Mon titre', content = 'Mon contenu'): void {
    const select = el.querySelector<HTMLSelectElement>('#topic')!;
    select.selectedIndex = topicIndex; // option 0 is the placeholder
    select.dispatchEvent(new Event('change'));
    type('#title', title);
    type('#content', content);
    fixture.detectChanges();
  }

  function submit(): void {
    el.querySelector('form')!.dispatchEvent(new Event('submit'));
    fixture.detectChanges();
  }

  it('offers every topic and has no author nor date field', () => {
    const options = Array.from(el.querySelectorAll('#topic option')).map((o) => o.textContent?.trim());
    expect(options).toEqual(['Sélectionner un thème', 'Java', 'Angular']);
    expect(el.querySelectorAll('input, textarea, select').length).toBe(3);
    expect(submitButton().disabled).toBe(true);
  });

  it('keeps the button disabled while a field is missing or blank', () => {
    fill(0);
    expect(submitButton().disabled).toBe(true);
    fill(1, '   ');
    expect(submitButton().disabled).toBe(true);
    expect(el.querySelector('.field-error')?.textContent).toContain('Le titre est obligatoire');
  });

  it('creates the post then opens it', () => {
    postService.create.mockReturnValue(of({ id: 42 }));
    fill();
    expect(submitButton().disabled).toBe(false);

    submit();

    expect(postService.create).toHaveBeenCalledWith({ topicId: 2, title: 'Mon titre', content: 'Mon contenu' });
    expect(router.navigate).toHaveBeenCalledWith(['/posts', 42]);
  });

  it('shows the validation errors of the API', () => {
    postService.create.mockReturnValue(
      throwError(
        () => new HttpErrorResponse({ status: 400, error: { errors: { title: 'Le titre est obligatoire' } } }),
      ),
    );
    fill();
    submit();

    expect(el.querySelector('.form-error')?.textContent).toContain('Le titre est obligatoire');
    expect(router.navigate).not.toHaveBeenCalled();
    expect(submitButton().disabled).toBe(false);
  });

  it('does not send an incomplete form, even if submitted', () => {
    submit();

    expect(postService.create).not.toHaveBeenCalled();
  });

  it('sends the post only once on a double submit', () => {
    postService.create.mockReturnValue(new Subject());
    fill();

    submit();
    submit();

    expect(postService.create).toHaveBeenCalledTimes(1);
    expect(submitButton().disabled).toBe(true);
  });

  it('shows an error when the topics cannot be loaded', async () => {
    topicService.getAll.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 500 })));
    fixture = TestBed.createComponent(PostCreateComponent);
    el = fixture.nativeElement;
    fixture.detectChanges();

    expect(el.querySelector('.form-error')?.textContent).toContain('Impossible de charger les thèmes.');
    expect(el.querySelectorAll('#topic option').length).toBe(1);
  });
});
