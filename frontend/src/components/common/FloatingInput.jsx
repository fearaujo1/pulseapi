import {
    forwardRef,
    useId,
    useState,
} from "react";

import {
    Eye,
    EyeOff,
} from "lucide-react";

const FloatingInput = forwardRef(
    function FloatingInput(
        {
            id: providedId,
            name,
            label,
            icon: Icon,
            type = "text",
            value = "",
            onChange,
            onBlur,
            onFocus,
            placeholder = "",
            autoComplete,
            autoFocus = false,
            disabled = false,
            required = false,
            readOnly = false,
            error,
            helperText,
            compact = false,
            className = "",
            inputClassName = "",
            ...inputProps
        },
        ref
    ) {
        const generatedId = useId();

        const inputId =
            providedId ??
            name ??
            generatedId;

        const errorId = error
            ? `${inputId}-error`
            : undefined;

        const helperId =
            !error && helperText
                ? `${inputId}-helper`
                : undefined;

        const [focused, setFocused] =
            useState(false);

        const [mostrarSenha, setMostrarSenha] =
            useState(false);

        const isPassword =
            type === "password";

        const inputType =
            isPassword && mostrarSenha
                ? "text"
                : type;

        const possuiValor =
            value !== null &&
            value !== undefined &&
            String(value).length > 0;

        const labelFlutuando =
            focused ||
            possuiValor;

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

        const describedBy =
            errorId ??
            helperId;

        return (
            <div
                className={`w-full ${className}`}
            >
                <div className="relative">
                    {Icon && (
                        <Icon
                            size={compact ? 16 : 17}
                            strokeWidth={1.8}
                            aria-hidden="true"
                            className={[
                                "pointer-events-none",
                                "absolute left-3 top-1/2 z-10",
                                "-translate-y-1/2",
                                "transition-colors",
                                error
                                    ? "text-red-400"
                                    : focused
                                        ? "text-blue-600"
                                        : "text-slate-400",
                            ].join(" ")}
                        />
                    )}

                    <input
                        {...inputProps}
                        ref={ref}
                        id={inputId}
                        name={name}
                        type={inputType}
                        value={value ?? ""}
                        onChange={handleChange}
                        onFocus={handleFocus}
                        onBlur={handleBlur}
                        placeholder={placeholder}
                        autoComplete={autoComplete}
                        autoFocus={autoFocus}
                        disabled={disabled}
                        required={required}
                        readOnly={readOnly}
                        aria-invalid={
                            Boolean(error)
                        }
                        aria-describedby={
                            describedBy
                        }
                        className={[
                            "peer w-full rounded-lg border",
                            "bg-white text-[13px]",
                            "text-slate-800 outline-none",
                            "transition",
                            "placeholder:text-transparent",
                            "focus:placeholder:text-slate-400",
                            compact
                                ? "h-10"
                                : "h-11",
                            Icon
                                ? "pl-10"
                                : "pl-3",
                            isPassword
                                ? "pr-11"
                                : "pr-3",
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
                            inputClassName,
                        ].join(" ")}
                    />

                    <label
                        htmlFor={inputId}
                        className={[
                            "pointer-events-none",
                            "absolute z-20",
                            "max-w-[calc(100%-3rem)]",
                            "truncate px-1",
                            "transition-all duration-150",
                            error
                                ? "text-red-500"
                                : focused
                                    ? "text-blue-600"
                                    : "text-slate-500",
                            disabled
                                ? "bg-slate-50"
                                : "bg-white",
                            labelFlutuando
                                ? [
                                    "-top-2",
                                    "left-2.5",
                                    "text-[10px]",
                                    "font-semibold",
                                ].join(" ")
                                : [
                                    "top-1/2",
                                    "-translate-y-1/2",
                                    "text-[12px]",
                                    "font-medium",
                                    Icon
                                        ? "left-9"
                                        : "left-2.5",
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

                    {isPassword && (
                        <button
                            type="button"
                            onClick={() =>
                                setMostrarSenha(
                                    (atual) => !atual
                                )
                            }
                            disabled={disabled}
                            aria-label={
                                mostrarSenha
                                    ? "Ocultar senha"
                                    : "Mostrar senha"
                            }
                            title={
                                mostrarSenha
                                    ? "Ocultar senha"
                                    : "Mostrar senha"
                            }
                            className={[
                                "absolute right-2 top-1/2",
                                "flex h-7 w-7",
                                "-translate-y-1/2",
                                "items-center justify-center",
                                "rounded-md",
                                "text-slate-400",
                                "transition",
                                "hover:bg-slate-100",
                                "hover:text-slate-700",
                                "focus-visible:outline-none",
                                "focus-visible:ring-2",
                                "focus-visible:ring-blue-500",
                                "disabled:cursor-not-allowed",
                            ].join(" ")}
                        >
                            {mostrarSenha ? (
                                <EyeOff
                                    size={16}
                                    aria-hidden="true"
                                />
                            ) : (
                                <Eye
                                    size={16}
                                    aria-hidden="true"
                                />
                            )}
                        </button>
                    )}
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

                {!error && helperText && (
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

export default FloatingInput;