import {
    forwardRef,
    useId,
    useState,
} from "react";

const FloatingTextarea = forwardRef(
    function FloatingTextarea(
        {
            id: providedId,
            name,
            label,
            value = "",
            onChange,
            onBlur,
            onFocus,
            placeholder = "",
            disabled = false,
            readOnly = false,
            required = false,
            error,
            helperText,
            rows = 4,
            className = "",
            textareaClassName = "",
            ...textareaProps
        },
        ref
    ) {
        const generatedId = useId();

        const textareaId =
            providedId ??
            name ??
            generatedId;

        const [focused, setFocused] =
            useState(false);

        const hasValue =
            value !== null &&
            value !== undefined &&
            String(value).length > 0;

        const labelFloating =
            focused ||
            hasValue;

        const errorId = error
            ? `${textareaId}-error`
            : undefined;

        const helperId =
            !error && helperText
                ? `${textareaId}-helper`
                : undefined;

        function handleFocus(event) {
            setFocused(true);
            onFocus?.(event);
        }

        function handleBlur(event) {
            setFocused(false);
            onBlur?.(event);
        }

        function handleChange(event) {
            onChange?.(
                event.target.value,
                event
            );
        }

        return (
            <div
                className={`w-full ${className}`}
            >
                <div className="relative">
                    <textarea
                        {...textareaProps}
                        ref={ref}
                        id={textareaId}
                        name={name}
                        value={value ?? ""}
                        onChange={handleChange}
                        onFocus={handleFocus}
                        onBlur={handleBlur}
                        placeholder={placeholder}
                        disabled={disabled}
                        readOnly={readOnly}
                        required={required}
                        rows={rows}
                        aria-invalid={
                            Boolean(error)
                        }
                        aria-describedby={
                            errorId ??
                            helperId
                        }
                        className={[
                            "min-h-28 w-full",
                            "resize-y rounded-lg",
                            "border bg-white",
                            "px-3 py-3",
                            "text-[13px]",
                            "text-slate-800",
                            "outline-none transition",
                            "placeholder:text-transparent",
                            "focus:placeholder:text-slate-400",
                            error
                                ? [
                                    "border-red-400",
                                    "focus:border-red-500",
                                    "focus:ring-3",
                                    "focus:ring-red-100",
                                ].join(" ")
                                : [
                                    "border-slate-200",
                                    "focus:border-blue-500",
                                    "focus:ring-3",
                                    "focus:ring-blue-100",
                                ].join(" "),
                            disabled
                                ? [
                                    "cursor-not-allowed",
                                    "bg-slate-50",
                                    "text-slate-500",
                                    "opacity-70",
                                ].join(" ")
                                : "",
                            readOnly
                                ? "bg-slate-50"
                                : "",
                            textareaClassName,
                        ].join(" ")}
                    />

                    <label
                        htmlFor={textareaId}
                        className={[
                            "pointer-events-none",
                            "absolute z-10 px-1",
                            "transition-all duration-150",
                            error
                                ? "text-red-500"
                                : focused
                                    ? "text-blue-600"
                                    : "text-slate-500",
                            disabled
                                ? "bg-slate-50"
                                : "bg-white",
                            labelFloating
                                ? [
                                    "-top-2",
                                    "left-2.5",
                                    "text-[10px]",
                                    "font-semibold",
                                ].join(" ")
                                : [
                                    "left-2.5",
                                    "top-3",
                                    "text-[12px]",
                                    "font-medium",
                                ].join(" "),
                        ].join(" ")}
                    >
                        {label}

                        {required && (
                            <span className="ml-0.5 text-red-500">
                                *
                            </span>
                        )}
                    </label>
                </div>

                {error && (
                    <p
                        id={errorId}
                        role="alert"
                        className="mt-1.5 text-[11px] font-medium text-red-600"
                    >
                        {error}
                    </p>
                )}

                {!error &&
                    helperText && (
                        <p
                            id={helperId}
                            className="mt-1.5 text-[11px] text-slate-500"
                        >
                            {helperText}
                        </p>
                    )}
            </div>
        );
    }
);

export default FloatingTextarea;