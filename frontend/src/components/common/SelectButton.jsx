import {
    useRef,
} from "react";

function SelectButton({
                          value,
                          options = [],
                          onChange,
                          disabled = false,
                          ariaLabel = "Selecionar opção",
                          className = "",
                      }) {
    const buttonsRef =
        useRef([]);

    function selectOption(
        option,
        index
    ) {
        if (
            disabled ||
            option.disabled
        ) {
            return;
        }

        onChange?.(
            option.value,
            option
        );

        window.requestAnimationFrame(
            () => {
                buttonsRef.current[
                    index
                    ]?.focus();
            }
        );
    }

    function moveSelection(
        currentIndex,
        direction
    ) {
        if (
            disabled ||
            options.length === 0
        ) {
            return;
        }

        let nextIndex =
            currentIndex;

        do {
            nextIndex =
                (
                    nextIndex +
                    direction +
                    options.length
                ) %
                options.length;
        } while (
            options[nextIndex]
                ?.disabled &&
            nextIndex !== currentIndex
            );

        selectOption(
            options[nextIndex],
            nextIndex
        );
    }

    function handleKeyDown(
        event,
        index
    ) {
        if (
            event.key ===
            "ArrowRight"
        ) {
            event.preventDefault();
            moveSelection(index, 1);
            return;
        }

        if (
            event.key ===
            "ArrowLeft"
        ) {
            event.preventDefault();
            moveSelection(index, -1);
            return;
        }

        if (event.key === "Home") {
            event.preventDefault();

            const firstEnabledIndex =
                options.findIndex(
                    (option) =>
                        !option.disabled
                );

            if (
                firstEnabledIndex >= 0
            ) {
                selectOption(
                    options[
                        firstEnabledIndex
                        ],
                    firstEnabledIndex
                );
            }

            return;
        }

        if (event.key === "End") {
            event.preventDefault();

            const lastEnabledIndex =
                options
                    .map(
                        (
                            option,
                            optionIndex
                        ) => ({
                            option,
                            optionIndex,
                        })
                    )
                    .reverse()
                    .find(
                        ({ option }) =>
                            !option.disabled
                    )
                    ?.optionIndex;

            if (
                lastEnabledIndex !==
                undefined
            ) {
                selectOption(
                    options[
                        lastEnabledIndex
                        ],
                    lastEnabledIndex
                );
            }
        }
    }

    return (
        <div
            role="radiogroup"
            aria-label={ariaLabel}
            className={[
                "inline-flex rounded-xl",
                "border border-slate-200",
                "bg-slate-100 p-1",
                className,
            ].join(" ")}
        >
            {options.map(
                (option, index) => {
                    const selected =
                        String(
                            option.value
                        ) ===
                        String(value);

                    const Icon =
                        option.icon;

                    return (
                        <button
                            key={
                                option.value
                            }
                            ref={(element) => {
                                buttonsRef.current[
                                    index
                                    ] = element;
                            }}
                            type="button"
                            role="radio"
                            aria-checked={
                                selected
                            }
                            disabled={
                                disabled ||
                                option.disabled
                            }
                            tabIndex={
                                selected
                                    ? 0
                                    : -1
                            }
                            onClick={() =>
                                selectOption(
                                    option,
                                    index
                                )
                            }
                            onKeyDown={(
                                event
                            ) =>
                                handleKeyDown(
                                    event,
                                    index
                                )
                            }
                            className={[
                                "inline-flex h-9",
                                "flex-1 items-center",
                                "justify-center gap-2",
                                "whitespace-nowrap",
                                "rounded-lg px-3.5",
                                "text-xs font-semibold",
                                "outline-none transition",
                                "focus-visible:ring-2",
                                "focus-visible:ring-blue-500",
                                "focus-visible:ring-offset-1",
                                selected
                                    ? [
                                        "bg-white",
                                        "text-blue-600",
                                        "shadow-sm",
                                    ].join(" ")
                                    : [
                                        "text-slate-500",
                                        "hover:bg-white/50",
                                        "hover:text-slate-800",
                                    ].join(" "),
                                disabled ||
                                option.disabled
                                    ? "cursor-not-allowed opacity-50"
                                    : "",
                            ].join(" ")}
                        >
                            {Icon && (
                                <Icon
                                    size={14}
                                    aria-hidden="true"
                                />
                            )}

                            {option.label}
                        </button>
                    );
                }
            )}
        </div>
    );
}

export default SelectButton;