DO $migration$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'assessment_questions'
          AND column_name = 'correct_option_index'
    ) THEN
        RETURN;
    END IF;

    ALTER TABLE public.assessment_question_options ADD COLUMN IF NOT EXISTS is_correct boolean;

    CREATE TEMP TABLE legacy_question_answers ON COMMIT DROP AS
        SELECT id AS question_id, correct_option_index AS option_index
        FROM public.assessment_questions;

    IF to_regclass('public.assessment_question_additional_answers') IS NOT NULL THEN
        INSERT INTO legacy_question_answers
        SELECT question_id, option_index FROM public.assessment_question_additional_answers;
    END IF;

    IF EXISTS (
        SELECT 1 FROM legacy_question_answers a
        LEFT JOIN public.assessment_question_options o USING (question_id, option_index)
        WHERE o.question_id IS NULL
    ) THEN
        RAISE EXCEPTION 'A saved correct answer has no matching question option';
    END IF;

    UPDATE public.assessment_question_options o
    SET is_correct = EXISTS (
        SELECT 1 FROM legacy_question_answers a
        WHERE a.question_id = o.question_id AND a.option_index = o.option_index
    );

    ALTER TABLE public.assessment_question_options ALTER COLUMN is_correct SET NOT NULL;
    ALTER TABLE public.assessment_questions DROP COLUMN correct_option_index;
    DROP TABLE IF EXISTS public.assessment_question_additional_answers;
END;
$migration$;
